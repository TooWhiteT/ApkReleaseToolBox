import androidx.compose.runtime.collectAsState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import bean.FixedChannelBean
import bean.LogMessageBean
import service.*
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.io.path.createTempDirectory
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class ToolboxTest {
    // 测试使用临时目录、独立的偏好节点和内存凭据，不读写真实发布配置。
    private val folder = createTempDirectory("apk-toolbox-ui").toFile()
    private val history = SignHistoryRepository(folder.resolve("history.json"), TestPasswordStore())
    private val channels = FixedChannelRepository(folder.resolve("fixed_channels.json"))
    private val prefs = Preferences.userRoot().node("apk-toolbox-test-${UUID.randomUUID()}")
    private val settings = TraySettingsRepository(prefs)
    private val runner = CommandRunner()
    private val model = UiViewModel(
        ConfigRepository(folder.resolve("sign.json").path, folder.resolve("protect.json").path, folder.resolve("channel.json").path),
        ReinforcementService(runner), ApkSignerService(runner), VasDollyService(runner), runner, settings, history, channels
    )

    @AfterTest
    fun cleanup() {
        prefs.removeNode()
        folder.deleteRecursively()
    }

    @Test
    fun newestSelectionWinsAndSwitchingAliasesHidesThePassword() = runDesktopComposeUiTest(1000, 1000) {
        val path = folder.resolve("shared.jks").apply { writeText("shared") }.path
        val first = SignHistoryEntry(keyStoreSha256(path), path, "first")
        val last = first.copy(alias = "last")
        history.remember(first, SignPasswords("store", "one"))
        history.remember(last, SignPasswords("store", "two"))
        mount()
        onNodeWithText("APK 签名").performClick()
        waitUntil(timeoutMillis = 3000) { model.tabIndex.value == 1 }
        runOnIdle {
            model.selectKeyStore(path, first)
            model.selectKeyStore(path)
        }
        waitUntil(timeoutMillis = 3000) { model.keyPassword.value == "two" }
        onNodeWithContentDescription("显示密钥密码").performClick()
        onNodeWithText("签名历史").performClick()
        onNodeWithText("shared.jks · first").performClick()
        waitUntil(timeoutMillis = 3000) { model.keyPassword.value == "one" }
        onNodeWithContentDescription("显示密钥密码").assertExists()
        assertEquals("first", model.keyAlias.value)
        assertEquals(path, model.keyStrokeFilePath.value)
    }

    @Test
    fun signingHistorySwitchesOnlyCredentialsAndRejectsAReplacedFile() = runDesktopComposeUiTest(960, 720) {
        val first = folder.resolve("one.jks").apply { writeText("one") }
        val second = folder.resolve("two.jks").apply { writeText("two") }
        history.remember(SignHistoryEntry(keyStoreSha256(first.path), first.path, "alpha"), SignPasswords("s1", "k1"))
        history.remember(SignHistoryEntry(keyStoreSha256(second.path), second.path, "beta"), SignPasswords("s2", "k2"))
        model.upSignTargetApkPath("input.apk")
        model.upSignShellPath("local-apksigner")
        mount()
        onNodeWithText("APK 签名").performClick()
        waitUntil(timeoutMillis = 3000) { model.tabIndex.value == 1 }
        onNodeWithText("V2").performClick()
        onNodeWithText("签名历史").performClick()
        onNodeWithText("one.jks · alpha").assertIsDisplayed().performClick()
        waitUntil(timeoutMillis = 3000) { model.keyPassword.value == "k1" }
        assertEquals(first.path, model.keyStrokeFilePath.value)
        assertEquals("s1", model.strokePassword.value)
        assertEquals("alpha", model.keyAlias.value)
        onNodeWithContentDescription("显示密钥密码").performClick()
        onNodeWithText("签名历史").performClick()
        onNodeWithText("two.jks · beta").performClick()
        waitUntil(timeoutMillis = 3000) { model.keyPassword.value == "k2" }
        assertEquals(second.path, model.keyStrokeFilePath.value)
        assertEquals("s2", model.strokePassword.value)
        assertEquals("beta", model.keyAlias.value)
        onNodeWithContentDescription("显示密钥密码").assertExists()
        assertEquals("input.apk", model.signTargetApkPath.value)
        assertEquals("local-apksigner", model.signShellPath.value)
        onNodeWithText("V2").assertIsOn()
        onNodeWithText("V4").assertIsOff()

        first.writeText("replacement")
        onNodeWithText("签名历史").performClick()
        onNodeWithText("one.jks · alpha").performClick()
        waitUntil(timeoutMillis = 3000) { model.logMsg.any { "已更换" in it.message } }
        assertTrue(model.keyPassword.value.isEmpty() && model.strokePassword.value.isEmpty())
        assertTrue(model.keyAlias.value.isEmpty())
        assertFalse(model.checkSignInfo().first)
    }

    @Test
    fun typedPathAndFilePickerRecoverMovedKeyStore() = runDesktopComposeUiTest(1000, 1000) {
        val first = folder.resolve("sign.jks").apply { writeText("same contents") }
        val entry = SignHistoryEntry(keyStoreSha256(first.path), first.path, "release")
        history.remember(entry, SignPasswords("store", "private"))
        val moved = folder.resolve("renamed.keystore")
        assertTrue(first.renameTo(moved))
        mount()
        onNodeWithText("APK 签名").performClick()
        waitUntil(timeoutMillis = 3000) { model.tabIndex.value == 1 }
        onNodeWithText("签名历史").performClick()
        onNodeWithText("sign.jks · release").performClick()
        waitUntil(timeoutMillis = 3000) { model.logMsg.any { "不存在" in it.message } }
        assertTrue(model.keyPassword.value.isEmpty())
        onNodeWithContentDescription("密钥库文件 · KeyStore").performTextReplacement(moved.path)
        waitUntil(timeoutMillis = 3000) { model.keyPassword.value == "private" }
        assertEquals(moved.path, history.entries.value.single().path)
        assertEquals("release", model.keyAlias.value)
        assertEquals("store", model.strokePassword.value)
        runOnIdle { model.selectKeyStore("") }
        assertTrue(model.strokePassword.value.isEmpty() && model.keyAlias.value.isEmpty() && model.keyPassword.value.isEmpty())
        runOnIdle { model.selectKeyStore(moved.path) }
        waitUntil(timeoutMillis = 3000) { model.keyPassword.value == "private" }
        onNodeWithText("签名历史").performClick()
        onNodeWithText("renamed.keystore · release").assertIsDisplayed()
    }

    private fun ComposeUiTest.mount() {
        setContent {
            Toolbox(model, settings.autoTransferEnabled.collectAsState().value, settings::saveAutoTransferEnabled)
        }
    }

    private fun ComposeUiTest.openFixedChannels() {
        mount()
        onNodeWithText("渠道生成").performClick()
        waitUntil(timeoutMillis = 3000) { model.tabIndex.value == 2 }
        onNodeWithText("固定渠道").performClick()
        waitUntil(timeoutMillis = 3000) { model.mode.value == 3 }
    }

    @Test
    fun fixedChannelEditsKeepSelectionsAndWriteTheNewValue() = runDesktopComposeUiTest(1000, 920) {
        openFixedChannels()
        onNodeWithText("华为").performClick()
        waitUntil(timeoutMillis = 3000) { model.selectedChannelValues == listOf("bg_and_huawei") }
        assertEquals(model.fixedChannels.value, channels.load(emptyList()))
        onNodeWithText("编辑渠道").performClick()
        onNodeWithText("编辑固定渠道").assertIsDisplayed()
        onNodeWithContentDescription("第 10 行显示名称").assertIsDisplayed()
        onNodeWithContentDescription("第 5 行显示名称").performTextReplacement(" 华为市场 ")
        onNodeWithContentDescription("第 5 行渠道 Value").performTextReplacement(" release_hw ")
        onNodeWithContentDescription("删除第 2 行").performClick()
        onNodeWithText("添加渠道").performClick()
        onNodeWithContentDescription("第 10 行显示名称").performTextReplacement("内部测试")
        onNodeWithContentDescription("第 10 行渠道 Value").performTextReplacement("internal")
        onNodeWithText("保存").performClick()
        waitUntil(timeoutMillis = 3000) { model.selectedChannelValues == listOf("release_hw") }
        onNodeWithText("华为市场").assertIsOn()
        onNodeWithText("360").assertDoesNotExist()
        onNodeWithText("内部测试").assertIsOff().performClick()
        waitUntil(timeoutMillis = 3000) { model.selectedChannelValues == listOf("release_hw", "internal") }
        assertEquals(model.fixedChannels.value, channels.load(listOf("bg_and_360")))
        onNodeWithText("编辑渠道").performClick()
        onNodeWithContentDescription("删除第 4 行").performClick()
        onNodeWithText("保存").performClick()
        waitUntil(timeoutMillis = 3000) { model.selectedChannelValues == listOf("internal") }
        assertEquals(9, channels.load(emptyList()).size)
    }

    @Test
    fun channelDraftValidationCancelAndRestoreDefaults() = runDesktopComposeUiTest(960, 720) {
        openFixedChannels()
        onNodeWithText("小米").performClick()
        waitUntil(timeoutMillis = 3000) { model.selectedChannelValues == listOf("bg_and_xiaomi") }
        val original = channels.load(emptyList())
        onNodeWithText("编辑渠道").performClick()
        onNodeWithContentDescription("第 1 行渠道 Value").performTextReplacement("bg_and_360")
        onNodeWithText("保存").performClick()
        onNodeWithText("第 2 行渠道 Value 重复").assertIsDisplayed()
        onNodeWithText("取消").performClick()
        assertEquals(original, channels.load(emptyList()))
        onNodeWithText("编辑渠道").performClick()
        onNodeWithContentDescription("第 1 行显示名称").performTextReplacement("自定义")
        onNodeWithText("保存").performClick()
        waitUntil(timeoutMillis = 3000) { model.fixedChannels.value.first().name == "自定义" }
        onNodeWithText("编辑渠道").performClick()
        onNodeWithText("恢复默认").performClick()
        onNodeWithText("返回编辑").performClick()
        onNodeWithText("恢复默认").performClick()
        onNodeWithText("确认恢复").performClick()
        assertEquals("自定义", channels.load(emptyList()).first().name)
        onNodeWithText("保存").performClick()
        waitUntil(timeoutMillis = 3000) { model.fixedChannels.value == FixedChannelBean.defaults }
        assertEquals(FixedChannelBean.defaults, channels.load(listOf("bg_and_xiaomi")))
        onNodeWithText("小米").assertIsOff()
    }

    @Test
    fun fixedChannelsMigrateOnceAndSupportLongListsAtMinimumSize() = runDesktopComposeUiTest(480, 420) {
        folder.resolve("channel.json").writeText("""{"mode":3,"checkChannels":["bg_and_huawei"]}""")
        model.loadVasDollyConfig()
        waitUntil(timeoutMillis = 3000) { model.selectedChannelValues == listOf("bg_and_huawei") }
        mount()
        onNodeWithText("渠道生成").performClick()
        waitUntil(timeoutMillis = 3000) { model.tabIndex.value == 2 }
        onRoot().performTouchInput { swipeUp(startY = 395f, endY = 125f, durationMillis = 680) }
        onNodeWithText("编辑渠道").assertIsDisplayed().performClick()
        onNodeWithText("添加渠道").assertIsDisplayed().performClick()
        onNodeWithContentDescription("第 11 行显示名称").assertIsDisplayed().performTextReplacement("测试渠道长名称")
        onNodeWithContentDescription("第 11 行渠道 Value").performTextReplacement("new_channel")
        onNodeWithText("保存").assertIsDisplayed().performClick()
        waitUntil(timeoutMillis = 3000) { model.fixedChannels.value.size == 11 }
        onNodeWithText("全选").assertIsDisplayed().performClick()
        waitUntil(timeoutMillis = 3000) { model.selectedChannelValues.size == 11 }
        assertTrue(channels.load(emptyList()).all { it.isSelected })
        model.loadVasDollyConfig()
        onNodeWithText("取消全选").performClick()
        waitUntil(timeoutMillis = 3000) { model.selectedChannelValues.isEmpty() }
        val reloaded = channels.load(listOf("bg_and_huawei"))
        assertTrue(reloaded.none { it.isSelected })
        assertEquals("new_channel", reloaded.last().value)
    }

    @Test
    fun formsUseViewModelStateAcrossPages() = runDesktopComposeUiTest(1000, 1000) {
        mount()
        onNodeWithText("待加固 APK").assertIsDisplayed()
        onNodeWithContentDescription("AKey").performTextInput("test-access")
        waitUntil(timeoutMillis = 3000) { model.baiduAKEY.value == "test-access" }
        onNodeWithText("APK 签名").performClick()
        waitUntil(timeoutMillis = 3000) { model.tabIndex.value == 1 }
        onNodeWithText("V2").performClick()
        waitUntil(timeoutMillis = 3000) { model.signV2State.value }
        onNodeWithText("渠道生成").performClick()
        waitUntil(timeoutMillis = 3000) { model.tabIndex.value == 2 }
        onNodeWithText("单渠道").assertIsSelected()
        onNodeWithText("批量输入").performClick()
        onNodeWithContentDescription("渠道名（用逗号分隔）").performTextInput("market1,market2")
        waitUntil(timeoutMillis = 3000) { model.channelArrays.value == listOf("market1", "market2") }
        onNodeWithText("文件导入").performClick()
        onNodeWithContentDescription("渠道列表文件").assertIsDisplayed()
        onNodeWithText("固定渠道").performClick()
        onNodeWithText("华为").performClick()
        waitUntil(timeoutMillis = 3000) { model.selectedChannelValues == listOf("bg_and_huawei") }
        onNodeWithText("全选").performClick()
        waitUntil(timeoutMillis = 3000) { model.selectedChannelValues.size == 10 }
        onNodeWithText("取消全选").performClick()
        waitUntil(timeoutMillis = 3000) { model.selectedChannelValues.isEmpty() }
        onNodeWithText("快速模式").performClick()
        onNodeWithText("多线程").performClick()
        waitUntil(timeoutMillis = 3000) { model.isFastMode.value && model.isMultiThreaded.value }
        onNodeWithText("APK 签名").performClick()
        onNodeWithText("V2").assertIsOn()
        onNodeWithText("V4").assertIsOff()
    }

    @Test
    fun pipelineUsesUpstreamOutputWithoutRequiringTwoManualInputs() = runDesktopComposeUiTest(1000, 1000) {
        model.updateNeedApkProtectPath("input.apk")
        model.updateApkProtectShellPath("apkprotect")
        model.updateAkey("test-key")
        model.updateSkey("test-secret")
        model.upSignShellPath("apksigner")
        model.upKeyStrokeFilePath("test.jks")
        model.upStrokePassword("test-store")
        model.upKeyAlias("test-alias")
        model.upKeyPassword("test-pass")
        model.upSignV3State(true)
        model.upVasDollyJarPath("VasDolly.jar")
        model.upSingleChannel("test-channel")
        settings.saveAutoTransferEnabled(true)
        mount()
        waitUntil(timeoutMillis = 3000) { model.checkInfo().first }
        onNodeWithText("渠道生成").performClick()
        waitUntil(timeoutMillis = 3000) { model.tabIndex.value == 2 }
        onNodeWithText("使用签名后的 APK").assertIsDisplayed()
        onNodeWithText("加固 → 签名 → 渠道生成").assertIsDisplayed()
        runOnIdle { settings.saveAutoTransferEnabled(false) }
        onNodeWithText("基准包路径不能为空").assertIsDisplayed()
        onNodeWithText("选择文件").assertIsDisplayed()
        assertFalse(model.checkInfo().first)
    }

    @Test
    fun invalidFormAndChannelDeleteCanBeDismissedWithoutRunning() = runDesktopComposeUiTest(960, 720) {
        mount()
        onNodeWithText("开始加固").performClick()
        onNodeWithText("请检查配置").assertIsDisplayed()
        onNodeWithText("知道了").performClick()
        assertFalse(model.taskState.value)
        onNodeWithText("渠道生成").performClick()
        waitUntil(timeoutMillis = 3000) { model.tabIndex.value == 2 }
        onNodeWithText("删除渠道").performClick()
        onNodeWithText("取消").performClick()
        assertTrue(model.logMsg.isEmpty())
    }

    @Test
    fun narrowLayoutKeepsConfigurationReachable() = runDesktopComposeUiTest(480, 640) {
        mount()
        onNodeWithText("APK 签名").performClick()
        waitUntil(timeoutMillis = 3000) { model.tabIndex.value == 1 }
        // 在水平分页区域内纵向滑动，验证手势能将外层表单滚到窗口内。
        onRoot().performTouchInput { swipeUp(startY = 550f, endY = 160f) }
        onNodeWithText("V4").assertIsDisplayed().performClick()
        waitUntil(timeoutMillis = 3000) { model.signV4State.value }
        onNodeWithText("开始签名").assertIsDisplayed()
        onNodeWithText("运行日志").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun transferAndLogControlsUseSharedState() = runDesktopComposeUiTest(1180, 884) {
        model.insertMsg(LogMessageBean("读取配置完成"))
        mount()
        onNodeWithText("自动传递").performClick()
        assertTrue(settings.autoTransferEnabled.value)
        onNodeWithText("启动流水线").assertIsDisplayed()
        runOnIdle { settings.saveAutoTransferEnabled(false) }
        onNodeWithText("开始加固").assertIsDisplayed()
        onNodeWithContentDescription("展开日志").performClick()
        onNodeWithText("读取配置完成").assertIsDisplayed()
        onNodeWithText("自动滚动").performClick().assertIsOff()
        onNodeWithContentDescription("收起日志").performClick()
        onNodeWithText("自动滚动").assertIsOff()
        onNodeWithContentDescription("展开日志").performClick()
        onRoot().performKeyInput { pressKey(Key.Escape) }
        onNodeWithText("开始加固").assertIsDisplayed()
        onNodeWithContentDescription("清空日志").performClick()
        onNodeWithText("暂无日志").assertIsDisplayed()
        assertTrue(model.logMsg.isEmpty())
    }
}
