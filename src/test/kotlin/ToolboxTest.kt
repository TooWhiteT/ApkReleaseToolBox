import androidx.compose.runtime.collectAsState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import bean.LogMessageBean
import service.*
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class ToolboxTest {
    // 仅使用独立的临时偏好节点，不加载或保存真实发布配置。
    private val prefs = Preferences.userRoot().node("apk-toolbox-test-${UUID.randomUUID()}")
    private val settings = TraySettingsRepository(prefs)
    private val runner = CommandRunner()
    private val model = UiViewModel(
        ConfigRepository(), ReinforcementService(runner), ApkSignerService(runner),
        VasDollyService(runner), runner, settings
    )

    @AfterTest
    fun cleanup() {
        prefs.removeNode()
    }

    private fun ComposeUiTest.mount() {
        setContent {
            Toolbox(model, settings.autoTransferEnabled.collectAsState().value, settings::saveAutoTransferEnabled)
        }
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
        waitUntil(timeoutMillis = 3000) { model.checkChannels.value == listOf("bg_and_huawei") }
        onNodeWithText("全选").performClick()
        waitUntil(timeoutMillis = 3000) { model.checkChannels.value.size == 10 }
        onNodeWithText("取消全选").performClick()
        waitUntil(timeoutMillis = 3000) { model.checkChannels.value.isEmpty() }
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
