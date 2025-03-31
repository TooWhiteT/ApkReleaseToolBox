import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bean.BuildInfoBean
import bean.LogMessageBean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import utils.isMac
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

class MainViewModel : ViewModel() {

    private val MACOS_CONFIG_PATH = "/Users/Shared/.tool_config.json"

    private val WINDOW_CONFIG_PATH = "C:\\Users\\.tool_config.json"

    private val _baseApkPath = MutableStateFlow("")

    val baseApkPath: StateFlow<String> = _baseApkPath

    private val _copyApkPath = MutableStateFlow("")

    val copyApkPath: StateFlow<String> = _copyApkPath

    private val _buildToolPath = MutableStateFlow("")

    val buildToolPath: StateFlow<String> = _buildToolPath

    private val _projectPath = MutableStateFlow("")

    val projectPath: StateFlow<String> = _projectPath

    private val _keyStrokePath = MutableStateFlow("")

    val keyStrokePath: StateFlow<String> = _keyStrokePath

    private val _keyPassword = MutableStateFlow("")

    val keyPassword: StateFlow<String> = _keyPassword

    private val _logMsg = mutableStateListOf<LogMessageBean>()

    val logMsg: List<LogMessageBean> = _logMsg

    private var taskJob: Job? = null

    private val _taskState = MutableStateFlow(false)

    val taskState: StateFlow<Boolean> = _taskState

    fun insertMsg(newMsg: LogMessageBean) {
        _logMsg.add(newMsg)
    }

    fun clearMsg() {
        _logMsg.clear()
    }

    fun checkInfo(): Pair<Boolean, String> {
        if (baseApkPath.value.isEmpty()) {
            return false to "基准包路径不能为空"
        }
        if (copyApkPath.value.isEmpty()) {
            return false to "Copy路径不能为空"
        }
        if (projectPath.value.isEmpty()) {
            return false to "项目路径不能为空"
        }
        if (buildToolPath.value.isEmpty()) {
            return false to "apksigner脚本路径不能为空"
        }
        if (keyStrokePath.value.isEmpty()) {
            return false to "KeyStroke路径不能为空"
        }
        if (keyPassword.value.isEmpty()) {
            return false to "KeyPassword不能为空"
        }
        return true to ""
    }

    fun getConfigFile(): String = if (isMac()) MACOS_CONFIG_PATH else WINDOW_CONFIG_PATH

    fun loadConfig() {
        val config = readFile(getConfigFile())
        val infoBean = Json.decodeFromString<BuildInfoBean>(config)
        viewModelScope.launch(Dispatchers.IO) {
            _baseApkPath.emit(infoBean.baseApkPath ?: "")
            _copyApkPath.emit(infoBean.copyApkPath ?: "")
            _projectPath.emit(infoBean.projectPath ?: "")
            _buildToolPath.emit(infoBean.buildToolPath ?: "")
            _keyStrokePath.emit(infoBean.keyStrokePath ?: "")
            _keyPassword.emit(infoBean.keyPassword ?: "")
        }
    }

    fun saveConfig() {
        val config = BuildInfoBean()
        config.baseApkPath = baseApkPath.value
        config.copyApkPath = copyApkPath.value
        config.projectPath = projectPath.value
        config.buildToolPath = buildToolPath.value
        config.keyStrokePath = keyStrokePath.value
        config.keyPassword = keyPassword.value

        val json = Json.encodeToString(config)
        writeFile(getConfigFile(), json)
    }

    fun startTask() {
        taskJob = viewModelScope.launch(Dispatchers.IO) {

            saveConfig()

            _taskState.emit(true)
            var targetApk: String = ""
            // 1. 将基准包copy到对应目录下 并重名为app_base.apk
            val copyRes = async(Dispatchers.IO) {
                try {
                    val sourceFile = File(baseApkPath.value)
                    val targetFile = File(copyApkPath.value, "app_base.apk")

                    targetApk = targetFile.absolutePath

                    val totalBytes = sourceFile.length() // 获取文件总大小
                    var copiedBytes: Long = 0
                    val bufferSize = 8192 // 缓冲区大小
                    val buffer = ByteArray(bufferSize)

                    FileInputStream(sourceFile).use { fis ->
                        BufferedInputStream(fis).use { bis ->
                            FileOutputStream(targetFile).use { fos ->
                                BufferedOutputStream(fos).use { bos ->
                                    var bytesRead: Int
                                    while (bis.read(buffer).also { bytesRead = it } != -1) {
                                        bos.write(buffer, 0, bytesRead)
                                        copiedBytes += bytesRead
//                                        insertMsg(LogMessageBean(message = "=====> $copiedBytes / $totalBytes <====="))
                                    }
                                }
                            }
                        }
                    }

                    insertMsg(LogMessageBean(message = "copy 文件大小:$totalBytes"))
                    return@async true
                } catch (e: IOException) {
                    e.printStackTrace()
                    insertMsg(LogMessageBean(message = "copy Error: ${e.message}"))
                    return@async false
                }
            }.await()

            if (copyRes) {
                insertMsg(LogMessageBean(message = "copy完成"))

                // 2. 使用apksigner脚本重签名
                val signRes = async(Dispatchers.IO) {
                    try {
                        // 构建 apksigner 命令
                        val command = listOf(
                            buildToolPath.value, "sign",
                            "--ks", keyStrokePath.value,
//                            "--ks-key-alias", keystoreAlias,
                            "--ks-pass", "pass:${keyPassword.value}",
                            "--key-pass", "pass:${keyPassword.value}",
//                            "--out", outputApkPath,
                            targetApk
                        )
                        // 使用 ProcessBuilder 执行命令
                        val processBuilder = ProcessBuilder(command)
                        // 合并标准错误和标准输出
                        processBuilder.redirectErrorStream(true)

                        val process = processBuilder.start()
                        // 读取命令输出
                        val output = process.inputStream.bufferedReader().use { it.readText() }
                        insertMsg(LogMessageBean(message = "签名输出${output}"))
                        // 等待命令执行完成
                        val exitCode = process.waitFor()
                        if (exitCode == 0) {
                            insertMsg(LogMessageBean(message = "APK 签名成功！"))
                            return@async true
                        } else {
                            insertMsg(LogMessageBean(message = "APK 签名失败！错误代码：$exitCode"))
                            return@async false
                        }
                    } catch (e: IOException) {
                        e.printStackTrace()
                        insertMsg(LogMessageBean(message = "sign Error: ${e.message}"))
                        return@async false
                    }
                }.await()

                if (signRes) {
                    insertMsg(LogMessageBean(message = "重签名完成"))

                    // 3. 使用项目gradlew脚本 执行 多渠道打包
                    val execRes = async(Dispatchers.IO) {
                        try {
                            // 构建 gradlew rebuildChannel 命令
                            val command = listOf(
                                if (isMac()) "./gradlew" else ".\\gradlew", "rebuildChannel"
                            )

                            // 使用 ProcessBuilder 执行命令
                            val processBuilder = ProcessBuilder(command)
                            processBuilder.directory(File(projectPath.value))
                            // 合并标准错误和标准输出
                            processBuilder.redirectErrorStream(true)

                            val process = processBuilder.start()
                            // 读取命令输出
                            val output = process.inputStream.bufferedReader().use { it.readText() }
                            insertMsg(LogMessageBean(message = "多渠道打包输出:${output}"))
                            // 等待命令执行完成
                            val exitCode = process.waitFor()
                            if (exitCode == 0) {
                                insertMsg(LogMessageBean(message = "多渠道打包输出成功！"))
                                return@async true
                            } else {
                                insertMsg(LogMessageBean(message = "多渠道打包输出失败！错误代码：$exitCode"))
                                return@async false
                            }
                        } catch (e: IOException) {
                            e.printStackTrace()
                            insertMsg(LogMessageBean(message = "rebuildChannel Error: ${e.message}"))
                            return@async false
                        }
                    }.await()

                    if (execRes) {
                        insertMsg(LogMessageBean(message = "多渠道打包脚本执行完成"))
                    } else {
                        insertMsg(LogMessageBean(message = "执行gradlew脚本失败"))
                        stopTask()
                    }
                } else {
                    insertMsg(LogMessageBean(message = "重签名失败"))
                    stopTask()
                }
            } else {
                // 复制失败 log输出
                insertMsg(LogMessageBean(message = "copy到目录下失败"))
                stopTask()
            }
            insertMsg(LogMessageBean(message = "完成！！！！！"))
            stopTask()
        }
    }

    fun stopTask() {
        taskJob?.cancel()
        taskJob = null
        viewModelScope.launch(Dispatchers.IO) {
            _taskState.emit(false)
        }
    }

    fun updateBuildInfoByBaseApkPath(baseApkPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _baseApkPath.emit(baseApkPath)
        }
    }

    fun updateBuildInfoByCopyApkPath(copyApkPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _copyApkPath.emit(copyApkPath)
        }
    }

    fun updateBuildInfoByBuildToolPath(buildToolPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _buildToolPath.emit(buildToolPath)
        }
    }

    fun updateBuildInfoByProjectPath(projectPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _projectPath.emit(projectPath)
        }
    }

    fun updateBuildInfoByKeyStrokePath(keyStrokePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _keyStrokePath.emit(keyStrokePath)
        }
    }

    fun updateBuildInfoByKeyPassword(keyPassword: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _keyPassword.emit(keyPassword)
        }
    }

    fun readFile(filePath: String): String {
        val file = File(filePath)
        if (file.exists()) {
            return file.readText(Charsets.UTF_8)
        } else {
            file.createNewFile()
            file.writeText("{}")
            return file.readText(Charsets.UTF_8)
        }
    }

    fun writeFile(filePath: String, content: String) {
        val file = File(filePath)
        if (file.exists()) {
            file.writeText(content, Charsets.UTF_8)
        }
    }
}