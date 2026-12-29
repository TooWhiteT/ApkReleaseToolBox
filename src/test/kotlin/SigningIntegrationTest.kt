import bean.FixedChannelBean
import bean.SignConfigBean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.Assume.assumeTrue
import service.*
import java.io.File
import java.util.UUID
import java.util.prefs.Preferences
import kotlin.io.path.createTempDirectory
import kotlin.test.*

/** 用临时 JKS 和本地 SDK 验证签名、验签、重启回填与失败保护。 */
class SigningIntegrationTest {
    private val folder = createTempDirectory("signing-test").toFile()
    private val settings = folder.resolve("settings.json")
    private val index = folder.resolve("history.json")
    private val store = TestPasswordStore()
    private val prefs = Preferences.userRoot().node("signing-test-${UUID.randomUUID()}")
    private val keystore = folder.resolve("test key.jks")
    private val runner = CommandRunner()

    private fun model() = UiViewModel(
        ConfigRepository(settings.path, folder.resolve("protect.json").path, folder.resolve("channel.json").path),
        ReinforcementService(runner), ApkSignerService(runner), VasDollyService(runner),
        runner, TraySettingsRepository(prefs), SignHistoryRepository(index, store),
        FixedChannelRepository(folder.resolve("fixed_channels.json"))
    )

    @AfterTest
    fun tearDown() {
        prefs.removeNode()
        folder.deleteRecursively()
    }

    private fun execute(vararg args: String) {
        val process = ProcessBuilder(*args).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        assertEquals(0, process.waitFor(), output)
    }

    private fun generateKeyStore() {
        execute(File(System.getProperty("java.home"), "bin/keytool").path, "-genkeypair",
            "-keystore", keystore.path, "-storetype", "JKS", "-keyalg", "RSA",
            "-alias", "release", "-dname", "CN=Fixture", "-storepass", "test-store", "-keypass", "test-private")
    }

    private suspend fun awaitCondition(condition: () -> Boolean) = withTimeout(15000) {
        while (!condition()) delay(10)
    }

    @Test
    fun pipelineDoesNotSaveHistoryOrPassOnAnUnverifiedApk() = runBlocking {
        assumeTrue(File("/bin/sh").canExecute())
        // 用本地脚本模拟加固、签名成功但验签失败，全程不调用外部加固服务。
        val tool = folder.resolve("fixture-tool")
        tool.writeText("""#!/bin/sh
            case "$1" in
              -akey=*) cp "${'$'}{3#-i=}" "${'$'}{4#-o=}" ;;
              sign) read -r store && read -r key ;;
              verify) exit 1 ;;
              *) exit 2 ;;
            esac
        """.trimIndent())
        assertTrue(tool.setExecutable(true))
        val apk = folder.resolve("fixture.apk").apply { writeText("fixture") }
        keystore.writeText("fixture-store")
        TraySettingsRepository(prefs).saveAutoTransferEnabled(true)
        val model = model()
        model.updateNeedApkProtectPath(apk.path)
        model.updateApkProtectShellPath(tool.path)
        model.updateAkey("fixture")
        model.updateSkey("fixture")
        model.upSignShellPath(tool.path)
        model.upKeyStrokeFilePath(keystore.path)
        model.upKeyAlias("release")
        model.upStrokePassword("test-store")
        model.upKeyPassword("test-private")
        model.upSignV2State(true)
        model.upVasDollyJarPath("unused.jar")
        model.upSingleChannel("unused")
        awaitCondition { model.checkInfo().first }
        model.startTask()
        awaitCondition { model.logMsg.isNotEmpty() && !model.taskState.value }
        assertTrue(model.logMsg.any { "APK 验证失败" in it.message })
        assertTrue(model.signHistory.value.isEmpty())
        assertFalse(index.exists())
        assertTrue(model.baseApkPath.value.isEmpty())
    }

    @Test
    fun migrationOnlyImportsCredentialsThatUnlockTheKey() = runBlocking {
        generateKeyStore()
        val legacy = SignConfigBean(keyStrokeFilePath = keystore.path, keyAlias = "release",
            strokePassword = "test-store", keyPassword = "test-private")
        assertFalse(SignHistoryRepository(index, store).importLegacy(legacy.copy(keyPassword = "incorrect")))
        assertFalse(index.exists())
        settings.writeText(Json.encodeToString(legacy))
        val model = model()
        model.loadSignConfig()
        awaitCondition { model.keyPassword.value == "test-private" }
        assertEquals("test-store", model.strokePassword.value)
        assertEquals("release", model.signHistory.value.single().alias)
        assertFalse(settings.readText().contains("test-store"))
        assertFalse(settings.readText().contains("test-private"))
    }

    private suspend fun signFixture(): UiViewModel {
        val sdk = File(System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT") ?: "")
        val tools = sdk.resolve("build-tools").listFiles()?.filter { it.resolve("apksigner").isFile }
            ?.maxByOrNull { it.name }
        val platform = sdk.resolve("platforms").listFiles()?.filter { it.resolve("android.jar").isFile }
            ?.maxByOrNull { it.name.removePrefix("android-").toIntOrNull() ?: 0 }
        assumeTrue("需要本地 Android SDK", tools != null && platform != null)
        generateKeyStore()
        val apk = folder.resolve("input.apk")
        val manifest = folder.resolve("AndroidManifest.xml")
        manifest.writeText("""<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="test.fixture">
            <uses-sdk android:minSdkVersion="24"/><application/></manifest>""")
        execute(tools!!.resolve("aapt2").path, "link", "-I", platform!!.resolve("android.jar").path,
            "--manifest", manifest.path, "-o", apk.path)

        val model = model()
        withContext(Dispatchers.Main) {
            model.updateTabIndex(1)
            model.upSignTargetApkPath(apk.path)
            model.upSignShellPath(tools.resolve("apksigner").path)
            model.selectKeyStore(keystore.path)
            model.upKeyAlias("release")
            model.upStrokePassword("test-store")
            model.upKeyPassword("test-private")
            model.upSignV2State(true)
        }
        awaitCondition { model.tabIndex.value == 1 && model.checkInfo().first }
        model.startTask()
        awaitCondition { model.logMsg.isNotEmpty() && !model.taskState.value }
        assertEquals("release", model.signHistory.value.single().alias, model.logMsg.joinToString())
        assertTrue(model.logMsg.any { "APK 验证成功" in it.message })
        return model
    }

    @Test
    fun fixedChannelsAreWrittenWithTheSelectedValuesAtTaskStart() = runBlocking {
        val model = signFixture()
        val jar = File("commandjar/VasDolly.jar").absolutePath
        val signed = folder.listFiles()!!.single { it.name.endsWith("_sign.apk") }
        val channels = listOf(
            FixedChannelBean("a", "华为渠道", "hw_custom", true),
            FixedChannelBean("b", "内部测试", "qa_custom", true),
            FixedChannelBean("c", "不生成", "skip")
        )
        model.saveFixedChannels(channels) { assertNull(it) }.join()
        model.updateTabIndex(2)
        model.upBaseApkPath(signed.path)
        model.upVasDollyJarPath(jar)
        model.upMode(3)
        awaitCondition { model.tabIndex.value == 2 && model.mode.value == 3 && model.checkInfo().first }
        model.clearMsg()
        model.startTask()
        model.toggleAllFixedChannels().join()
        awaitCondition { model.logMsg.isNotEmpty() && !model.taskState.value }
        assertTrue(model.logMsg.any { "多渠道生成脚本执行成功" in it.message }, model.logMsg.joinToString())
        val outputs = folder.walkTopDown().filter { it.extension == "apk" && it != signed && it.name != "input.apk" }.toList()
        assertEquals(2, outputs.size, model.logMsg.joinToString())
        val actual = outputs.map {
            val read = runner.run(listOf("java", "-jar", jar, "get", "-c", it.path), "ReadChannel")
            assertTrue(read.isSuccess, read.output)
            read.output.lineSequence().single { line -> line.startsWith("Channel: ") }
                .removePrefix("Channel: ").substringBefore(",len=")
        }
        assertEquals(setOf("hw_custom", "qa_custom"), actual.toSet())
    }

    @Test
    fun verifiedSigningRestoresAfterRestartAndWrongPasswordDoesNotReplaceIt() = runBlocking {
        val model = signFixture()
        val output = model.logMsg.joinToString() + index.readText() + settings.readText()
        assertFalse("test-store" in output || "test-private" in output)

        model.clearMsg()
        model.upKeyPassword("wrong-password")
        model.startTask()
        awaitCondition { model.logMsg.isNotEmpty() && !model.taskState.value }
        assertTrue(model.logMsg.any { "签名失败" in it.message })
        val restarted = model()
        restarted.loadSignConfig()
        awaitCondition { restarted.keyPassword.value.isNotEmpty() }
        assertEquals("test-private", restarted.keyPassword.value)
        assertTrue(restarted.signV2State.value)
    }
}
