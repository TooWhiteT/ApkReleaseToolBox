import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bean.LogMessageBean
import bean.SignConfigBean
import bean.VasDollyConfigBean
import kotlinx.coroutines.CoroutineScope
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

class UiViewModel : ViewModel() {

    private val _tabIndex = MutableStateFlow(0)
    val tabIndex: StateFlow<Int> = _tabIndex

    fun updateTabIndex(index: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            _tabIndex.emit(index)
        }
    }

    // region 签名相关
    private val _signTargetApkPath = MutableStateFlow("")
    val signTargetApkPath: StateFlow<String> = _signTargetApkPath

    private val _signShellPath = MutableStateFlow("")
    val signShellPath: StateFlow<String> = _signShellPath

    private val _keyStrokeFilePath = MutableStateFlow("")
    val keyStrokeFilePath: StateFlow<String> = _keyStrokeFilePath

    private val _strokePassword = MutableStateFlow("")
    val strokePassword: StateFlow<String> = _strokePassword

    private val _keyAlias = MutableStateFlow("")
    val keyAlias: StateFlow<String> = _keyAlias

    private val _keyPassword = MutableStateFlow("")
    val keyPassword: StateFlow<String> = _keyPassword

    private val _signV1State = MutableStateFlow(false)
    val signV1State: StateFlow<Boolean> = _signV1State

    private val _signV2State = MutableStateFlow(false)
    val signV2State: StateFlow<Boolean> = _signV2State

    private val _signV3State = MutableStateFlow(false)
    val signV3State: StateFlow<Boolean> = _signV3State

    private val _signV4State = MutableStateFlow(false)
    val signV4State: StateFlow<Boolean> = _signV4State

    fun upSignTargetApkPath(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _signTargetApkPath.emit(path)
        }
    }

    fun upSignShellPath(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _signShellPath.emit(path)
        }
    }

    fun upKeyStrokeFilePath(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _keyStrokeFilePath.emit(path)
        }
    }

    fun upStrokePassword(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _strokePassword.emit(path)
        }
    }

    fun upKeyAlias(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _keyAlias.emit(path)
        }
    }

    fun upKeyPassword(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _keyPassword.emit(path)
        }
    }

    fun upSignV1State(state: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            _signV1State.emit(state)
        }
    }

    fun upSignV2State(state: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            _signV2State.emit(state)
        }
    }

    fun upSignV3State(state: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            _signV3State.emit(state)
        }
    }

    fun upSignV4State(state: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            _signV4State.emit(state)
        }
    }
    // endregion

    // region 多渠道信息
    private val _isMultiThreaded = MutableStateFlow<Boolean>(false)
    val isMultiThreaded: StateFlow<Boolean> = _isMultiThreaded

    private val _isFastMode = MutableStateFlow(false)
    val isFastMode: StateFlow<Boolean> = _isFastMode

    private val _channelFilePath = MutableStateFlow("")
    val channelFilePath: StateFlow<String> = _channelFilePath

    private val _channelArrays = MutableStateFlow<MutableList<String>>(mutableListOf())
    val channelArrays: StateFlow<MutableList<String>> = _channelArrays

    private val _checkChannels = MutableStateFlow<MutableList<String>>(mutableListOf())
    val checkChannels: StateFlow<MutableList<String>> = _checkChannels

    private val _singleChannelName = MutableStateFlow("")
    val singleChannelName: StateFlow<String> = _singleChannelName

    private val _mode = MutableStateFlow(0)
    val mode: StateFlow<Int> = _mode

    private val _baseApkPath = MutableStateFlow("")
    val baseApkPath: StateFlow<String> = _baseApkPath

    private val _vasDollyJarPath = MutableStateFlow("")
    val vasDollyJarPath: StateFlow<String> = _vasDollyJarPath

    fun upBaseApkPath(baseApkPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _baseApkPath.emit(baseApkPath)
        }
    }

    fun upVasDollyJarPath(vasDollyJarPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _vasDollyJarPath.emit(vasDollyJarPath)
        }
    }

    fun upMode(mode: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            _mode.emit(mode)
        }
    }

    fun upSingleChannel(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _singleChannelName.emit(path)
        }
    }

    fun upChannels(list: MutableList<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            _channelArrays.emit(list)
        }
    }

    fun upCheckChannels(list: MutableList<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            _checkChannels.emit(list)
        }
    }

    fun upChannelFilePath(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _channelFilePath.emit(path)
        }
    }

    fun upFastMode(flag: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            _isFastMode.emit(flag)
        }
    }

    fun upMultiThreaded(flag: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            _isMultiThreaded.emit(flag)
        }
    }
    // endregion

    // region 日志信息 命令行执行信息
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
    // endregion

    // region 配置读写
    fun loadSignConfig() {
        val config = readFile(Constant.signConfigFilePath)
        val infoBean = Json.decodeFromString<SignConfigBean>(config)
        viewModelScope.launch(Dispatchers.IO) {
            _signTargetApkPath.emit(infoBean.signTargetApkPath ?: "")
            _signShellPath.emit(infoBean.signShellPath ?: "")
            _keyStrokeFilePath.emit(infoBean.keyStrokeFilePath ?: "")
            _strokePassword.emit(infoBean.strokePassword ?: "")
            _keyAlias.emit(infoBean.keyAlias ?: "")
            _keyPassword.emit(infoBean.keyPassword ?: "")
            _signV1State.emit(infoBean.isV1Sign)
            _signV2State.emit(infoBean.isV2Sign)
            _signV3State.emit(infoBean.isV3Sign)
            _signV4State.emit(infoBean.isV4Sign)
        }
    }

    fun loadVasDollyConfig() {
        val config = readFile(Constant.vasDollyConfigFilePath)
        val infoBean = Json.decodeFromString<VasDollyConfigBean>(config)
        viewModelScope.launch(Dispatchers.IO) {
            _baseApkPath.emit(infoBean.baseApkPath ?: "")
            _vasDollyJarPath.emit(infoBean.vasDollyJarPath ?: "")
            _checkChannels.emit(infoBean.checkChannels?.toMutableList() ?: mutableListOf())
            _mode.emit(infoBean.mode)
            _singleChannelName.emit(infoBean.singleChannelName ?: "")
            _channelArrays.emit(infoBean.channelArrays?.toMutableList() ?: mutableListOf())
            _channelFilePath.emit(infoBean.channelFilePath ?: "")
            _isFastMode.emit(infoBean.isFastMode)
            _isMultiThreaded.emit(infoBean.isMultiThreaded)
        }
    }

    fun saveSignConfig() {
        val config = SignConfigBean()

        config.isV1Sign = signV1State.value
        config.isV2Sign = signV2State.value
        config.isV3Sign = signV3State.value
        config.isV4Sign = signV4State.value
        config.signTargetApkPath = _signTargetApkPath.value
        config.keyStrokeFilePath = _keyStrokeFilePath.value
        config.keyAlias = _keyAlias.value
        config.keyPassword = _keyPassword.value
        config.strokePassword = _strokePassword.value
        config.signShellPath = _signShellPath.value

        val json = Json.encodeToString(config)
        writeFile(Constant.signConfigFilePath, json)
    }

    fun saveVasDollyConfig() {
        val config = VasDollyConfigBean()

        config.baseApkPath = _baseApkPath.value
        config.vasDollyJarPath = _vasDollyJarPath.value
        config.mode = _mode.value
        config.singleChannelName = _singleChannelName.value
        config.channelArrays = _channelArrays.value
        config.checkChannels = _checkChannels.value
        config.channelFilePath = _channelFilePath.value
        config.isFastMode = _isFastMode.value
        config.isMultiThreaded = _isMultiThreaded.value

        val json = Json.encodeToString(config)
        writeFile(Constant.vasDollyConfigFilePath, json)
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
    // endregion

    // region 检查表单
    fun checkInfo(): Pair<Boolean, String> {
        return when (tabIndex.value) {
            0 -> {
                checkSignInfo()
            }
            1 -> {
                checkVasDollyInfo()
            }
            else -> {
                checkSignInfo()
            }
        }
    }

    fun checkSignInfo(): Pair<Boolean, String> {
        if (signTargetApkPath.value.isEmpty()) {
            return false to "签名包路径不能为空"
        }
        if (signShellPath.value.isEmpty()) {
            return false to "签名脚本未配置"
        }
        if (keyStrokeFilePath.value.isEmpty()) {
            return false to "keyStrokeFile路径不能为空"
        }
        if (strokePassword.value.isEmpty()) {
            return false to "keyStrokePassword不能为空"
        }
        if (keyAlias.value.isEmpty()) {
            return false to "keyAlias不能为空"
        }
        if (keyPassword.value.isEmpty()) {
            return false to "keyPassword不能为空"
        }
        return true to ""
    }

    fun checkVasDollyInfo(): Pair<Boolean, String> {
        if (baseApkPath.value.isEmpty()) {
            return false to "基准包路径不能为空"
        }
        if (vasDollyJarPath.value.isEmpty()) {
            return false to "VasDolly脚本未配置"
        }
        when (mode.value) {
            0 -> {
                if (singleChannelName.value.isEmpty()) {
                    return false to "渠道名不能为空"
                }
            }
            1 -> {
                if (channelArrays.value.isEmpty()) {
                    return false to "渠道名不能为空"
                }
            }
            2 -> {
                if (channelFilePath.value.isEmpty()) {
                    return false to "渠道名文件不能为空"
                }
            }
            3 -> {
                if (checkChannels.value.isEmpty()) {
                    return false to "渠道名不能为空"
                }
            }
        }
        return true to ""
    }
    // endregion

    // region 任务
    fun stopTask() {
        taskJob?.cancel()
        taskJob = null
        viewModelScope.launch(Dispatchers.IO) {
            _taskState.emit(false)
        }
    }

    fun startTask() {
        taskJob = viewModelScope.launch(Dispatchers.IO) {
            _taskState.emit(true)
            if (tabIndex.value == 0) {
                saveSignConfig()
                signTask()
            } else {
                saveVasDollyConfig()
                vasDollyTask()
            }
        }
    }

    private suspend fun CoroutineScope.signTask() {
        var targetApk = signTargetApkPath.value
        // copy 源apk 进行签名
        val copyRes = async(Dispatchers.IO) {
            try {
                val sourceFile = File(signTargetApkPath.value)
                val targetFile = File(sourceFile.parent, "app_sign_${System.currentTimeMillis()}.apk")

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
            insertMsg(LogMessageBean(message = "备份APK over"))

            val signRes = async(Dispatchers.IO) {
                try {
                    // 构建 apksigner 命令
                    val command = listOf(
                        signShellPath.value, "sign",
                        "--ks", keyStrokeFilePath.value,
                        "--ks-key-alias", keyAlias.value,
                        "--ks-pass", "pass:${strokePassword.value}",
                        "--key-pass", "pass:${keyPassword.value}",
                        "--v1-signing-enabled", if (signV1State.value) "true" else "false",
                        "--v2-signing-enabled", if (signV2State.value) "true" else "false",
                        "--v3-signing-enabled", if (signV3State.value) "true" else "false",
                        "--v4-signing-enabled", if (signV4State.value) "true" else "false",
                        targetApk
                    )

                    // 使用 ProcessBuilder 执行命令
                    val processBuilder = ProcessBuilder(command)

                    println("SignTask CMD:${processBuilder.command().joinToString(" ")}")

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

            // 验证签名
            if (signRes) {
                insertMsg(LogMessageBean(message = "签名APK over"))

                val verifyRes = async(Dispatchers.IO) {
                    try {
                        // 构建 apksigner 命令
                        val command = listOf(
                            signShellPath.value, "verify",
                            "-v",
                            "--print-certs",
                            targetApk
                        )
                        // 使用 ProcessBuilder 执行命令
                        val processBuilder = ProcessBuilder(command)

                        println("SignTask CMD:${processBuilder.command().joinToString(" ")}")

                        // 合并标准错误和标准输出
                        processBuilder.redirectErrorStream(true)

                        val process = processBuilder.start()
                        // 读取命令输出
                        val output = process.inputStream.bufferedReader().use { it.readText() }
                        insertMsg(LogMessageBean(message = "验证输出${output}"))
                        // 等待命令执行完成
                        val exitCode = process.waitFor()
                        if (exitCode == 0) {
                            insertMsg(LogMessageBean(message = "APK 验证成功！"))
                            return@async true
                        } else {
                            insertMsg(LogMessageBean(message = "APK 验证失败！错误代码：$exitCode"))
                            return@async false
                        }
                    } catch (e: IOException) {
                        e.printStackTrace()
                        insertMsg(LogMessageBean(message = "sign verify Error: ${e.message}"))
                        return@async false
                    }
                }.await()

                if (verifyRes) {
                    insertMsg(LogMessageBean(message = "APK验证完成"))
                } else {
                    insertMsg(LogMessageBean(message = "APK验证失败"))
                    stopTask()
                }
            } else {
                insertMsg(LogMessageBean(message = "签名失败 ！！！"))
                stopTask()
            }
        } else {
            insertMsg(LogMessageBean(message = "Copy失败 ！！！"))
            stopTask()
        }
        insertMsg(LogMessageBean(message = "完成！！！！！"))
        stopTask()
    }

    private suspend fun CoroutineScope.vasDollyTask() {
        val execRes = async(Dispatchers.IO) {
            try {
                // 构建 vasDolly 命令
                val command = mutableListOf<String>(
                    "java",
                    "-jar",
                    vasDollyJarPath.value,
                    "put"
                )

                when (mode.value) {
                    0 -> {
                        command.add("-c")
                        command.add(singleChannelName.value)
                        command.add(baseApkPath.value)
                        command.add(baseApkPath.value)
                    }
                    1 -> {
                        command.add(if (isMultiThreaded.value) "-mtc" else "-c")
                        command.add(channelArrays.value.joinToString(","))
                        if (isFastMode.value) {
                            command.add("-f")
                        }
                        command.add(baseApkPath.value)
                        command.add(File(baseApkPath.value).parent)
                    }
                    2 -> {
                        command.add(if (isMultiThreaded.value) "-mtc" else "-c")
                        command.add(channelFilePath.value)
                        if (isFastMode.value) {
                            command.add("-f")
                        }
                        command.add(baseApkPath.value)
                        command.add(File(baseApkPath.value).parent)
                    }
                    3 -> {
                        command.add(if (isMultiThreaded.value) "-mtc" else "-c")
                        // 与 1 相似
                        command.add(checkChannels.value.joinToString(","))
                        if (isFastMode.value) {
                            command.add("-f")
                        }
                        command.add(baseApkPath.value)
                        command.add(File(baseApkPath.value).parent)
                    }
                }

                // 使用 ProcessBuilder 执行命令
                val processBuilder = ProcessBuilder(command)

                println("VasDollyTask CMD:${processBuilder.command().joinToString(" ")}")

                // 合并标准错误和标准输出
                processBuilder.redirectErrorStream(true)

                val process = processBuilder.start()
                // 读取命令输出
                val output = process.inputStream.bufferedReader().use { it.readText() }
                insertMsg(LogMessageBean(message = "VasDolly输出${output}"))
                // 等待命令执行完成
                val exitCode = process.waitFor()
                if (exitCode == 0) {
                    insertMsg(LogMessageBean(message = "VasDolly 命令执行成功！"))
                    return@async true
                } else {
                    insertMsg(LogMessageBean(message = "VasDolly 命令执行失败！错误代码：$exitCode"))
                    return@async false
                }
            } catch (e: IOException) {
                e.printStackTrace()
                insertMsg(LogMessageBean(message = "VasDolly Error: ${e.message}"))
                return@async false
            }
        }.await()
        if (execRes) {
            insertMsg(LogMessageBean(message = "多渠道生成脚本执行成功"))
        } else {
            insertMsg(LogMessageBean(message = "多渠道生成脚本执行失败"))
            stopTask()
        }
        insertMsg(LogMessageBean(message = "多渠道生成Task 执行完毕"))
        stopTask()
    }

    fun getApkVerifyInfo() {
        if (baseApkPath.value.isEmpty() || vasDollyJarPath.value.isEmpty()) {
            insertMsg(LogMessageBean(message = "基准包 或 VasDolly Jar 不能为空"))
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _taskState.emit(true)
            async(Dispatchers.IO) {
                try {
                    val command = listOf<String>(
                        "java",
                        "-jar",
                        vasDollyJarPath.value,
                        "get",
                        "-s",
                        baseApkPath.value
                    )
                    // 使用 ProcessBuilder 执行命令
                    val processBuilder = ProcessBuilder(command)

                    println("VasDollyTask CMD:${processBuilder.command().joinToString(" ")}")

                    // 合并标准错误和标准输出
                    processBuilder.redirectErrorStream(true)

                    val process = processBuilder.start()
                    // 读取命令输出
                    val output = process.inputStream.bufferedReader().use { it.readText() }
                    insertMsg(LogMessageBean(message = "VasDolly输出${output}"))
                    // 等待命令执行完成
                    val exitCode = process.waitFor()
                } catch (e: IOException) {
                    e.printStackTrace()
                    _taskState.emit(false)
                }
            }.await()
            _taskState.emit(false)
        }
    }

    fun removeApkChannel() {
        if (baseApkPath.value.isEmpty() || vasDollyJarPath.value.isEmpty()) {
            insertMsg(LogMessageBean(message = "基准包 或 VasDolly Jar 不能为空"))
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _taskState.emit(true)
            async(Dispatchers.IO) {
                try {
                    val command = listOf<String>(
                        "java",
                        "-jar",
                        vasDollyJarPath.value,
                        "remove",
                        "-c",
                        baseApkPath.value
                    )
                    // 使用 ProcessBuilder 执行命令
                    val processBuilder = ProcessBuilder(command)

                    println("VasDollyTask CMD:${processBuilder.command().joinToString(" ")}")

                    // 合并标准错误和标准输出
                    processBuilder.redirectErrorStream(true)

                    val process = processBuilder.start()
                    // 读取命令输出
                    val output = process.inputStream.bufferedReader().use { it.readText() }
                    insertMsg(LogMessageBean(message = "VasDolly输出${output}"))
                    // 等待命令执行完成
                    val exitCode = process.waitFor()
                } catch (e: IOException) {
                    e.printStackTrace()
                    _taskState.emit(false)
                }
            }.await()
            _taskState.emit(false)
        }
    }

    fun getApkChannelInfo() {
        if (baseApkPath.value.isEmpty() || vasDollyJarPath.value.isEmpty()) {
            insertMsg(LogMessageBean(message = "基准包 或 VasDolly Jar 不能为空"))
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _taskState.emit(true)
            async(Dispatchers.IO) {
                try {
                    val command = listOf<String>(
                        "java",
                        "-jar",
                        vasDollyJarPath.value,
                        "get",
                        "-c",
                        baseApkPath.value
                    )
                    // 使用 ProcessBuilder 执行命令
                    val processBuilder = ProcessBuilder(command)

                    println("VasDollyTask CMD:${processBuilder.command().joinToString(" ")}")

                    // 合并标准错误和标准输出
                    processBuilder.redirectErrorStream(true)

                    val process = processBuilder.start()
                    // 读取命令输出
                    val output = process.inputStream.bufferedReader().use { it.readText() }
                    insertMsg(LogMessageBean(message = "VasDolly输出${output}"))
                    // 等待命令执行完成
                    val exitCode = process.waitFor()
                } catch (e: IOException) {
                    e.printStackTrace()
                    _taskState.emit(false)
                }
            }.await()
            _taskState.emit(false)
        }
    }
    // endregion

}