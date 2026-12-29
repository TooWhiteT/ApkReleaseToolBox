import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bean.FixedChannelBean
import bean.LogMessageBean
import bean.ReinforcementConfigBean
import bean.SignConfigBean
import bean.VasDollyConfigBean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import service.ApkSignRequest
import service.ApkSignResult
import service.ApkSignerService
import service.CommandRunner
import service.ConfigRepository
import service.FixedChannelRepository
import service.ReinforcementRequest
import service.ReinforcementService
import service.SignHistoryEntry
import service.SignHistoryRepository
import service.SignPasswords
import service.TraySettingsRepository
import service.VasDollyRequest
import service.VasDollyService
import service.keyStoreSha256

/**
 * 主页面状态容器。
 *
 * ViewModel 只负责 UI 状态、表单校验、请求对象组装和日志转发；
 * 配置读写与外部命令执行通过 Koin 注入的 service/repository 完成。
 */
class UiViewModel(
    private val configRepository: ConfigRepository,
    private val reinforcementService: ReinforcementService,
    private val apkSignerService: ApkSignerService,
    private val vasDollyService: VasDollyService,
    private val commandRunner: CommandRunner,
    private val traySettingsRepository: TraySettingsRepository,
    private val signHistoryRepository: SignHistoryRepository,
    private val fixedChannelRepository: FixedChannelRepository
) : ViewModel() {

    private val _tabIndex = MutableStateFlow(0)
    val tabIndex: StateFlow<Int> = _tabIndex

    fun updateTabIndex(index: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            _tabIndex.emit(index)
        }
    }

    // region 加固相关
    private val _baiduAKEY = MutableStateFlow("")
    val baiduAKEY: StateFlow<String> = _baiduAKEY

    private val _baiduSKEY = MutableStateFlow("")
    val baiduSKEY: StateFlow<String> = _baiduSKEY

    private val _apkProtectShellPath = MutableStateFlow("")
    val apkProtectShellPath: StateFlow<String> = _apkProtectShellPath

    private val _needApkProtectPath = MutableStateFlow("")
    val needApkProtectPath: StateFlow<String> = _needApkProtectPath

    fun updateAkey(key: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _baiduAKEY.emit(key)
        }
    }

    fun updateSkey(key: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _baiduSKEY.emit(key)
        }
    }

    fun updateNeedApkProtectPath(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _needApkProtectPath.emit(path)
        }
    }

    fun updateApkProtectShellPath(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _apkProtectShellPath.emit(path)
        }
    }
    // endregion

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

    val signHistory = signHistoryRepository.entries
    private var lookupJob: Job? = null
    private var selectedSha256: String? = null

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
        selectKeyStore(path, typing = true)
    }

    fun selectKeyStore(path: String, history: SignHistoryEntry? = null, typing: Boolean = false) {
        lookupJob?.cancel()
        selectedSha256 = null
        _keyStrokeFilePath.value = path
        _strokePassword.value = ""
        _keyAlias.value = ""
        _keyPassword.value = ""
        if (path.isBlank()) return

        lookupJob = viewModelScope.launch {
            // 手输路径时等待输入暂停。浏览、拖入和下拉选择立即匹配。
            if (typing) delay(200)
            val sha256 = withContext(Dispatchers.IO) {
                runCatching { keyStoreSha256(path) }.getOrNull()
            }
            if (sha256 == null) {
                if (!typing) insertMsg("密钥库文件不存在或无法读取，请重新选择文件")
                return@launch
            }
            if (history != null && sha256 != history.fileSha256) {
                insertMsg("历史路径中的密钥库已更换，请重新选择文件")
                return@launch
            }
            selectedSha256 = sha256
            val entry = withContext(Dispatchers.IO) {
                runCatching { signHistoryRepository.match(sha256, path, history?.alias) }
            }.getOrElse {
                insertMsg("无法读取或更新签名历史，请手动填写签名信息")
                return@launch
            } ?: return@launch
            val passwords = withContext(Dispatchers.IO) { signHistoryRepository.passwords(entry) }
            _keyAlias.value = entry.alias
            if (passwords != null) {
                _strokePassword.value = passwords.storePassword
                _keyPassword.value = passwords.keyPassword
            } else {
                insertMsg("未能从系统凭据库读取签名密码，请手动填写")
            }
        }
    }

    fun upStrokePassword(path: String) {
        lookupJob?.cancel()
        _strokePassword.value = path
    }

    fun upKeyAlias(path: String) {
        lookupJob?.cancel()
        _keyAlias.value = path
    }

    fun upKeyPassword(path: String) {
        lookupJob?.cancel()
        _keyPassword.value = path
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
    private val _isMultiThreaded = MutableStateFlow(false)
    val isMultiThreaded: StateFlow<Boolean> = _isMultiThreaded

    private val _isFastMode = MutableStateFlow(false)
    val isFastMode: StateFlow<Boolean> = _isFastMode

    private val _channelFilePath = MutableStateFlow("")
    val channelFilePath: StateFlow<String> = _channelFilePath

    private val _channelArrays = MutableStateFlow<MutableList<String>>(mutableListOf())
    val channelArrays: StateFlow<MutableList<String>> = _channelArrays

    // 加载、勾选和编辑在同一队列中读写，以免快速连点覆盖前一次选择。
    private val channelIO = Dispatchers.IO.limitedParallelism(1)
    private val _fixedChannels = MutableStateFlow(FixedChannelBean.defaults)
    val fixedChannels: StateFlow<List<FixedChannelBean>> = _fixedChannels
    val selectedChannelValues: List<String>
        get() = fixedChannels.value.filter { it.isSelected }.map { it.value }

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

    fun toggleFixedChannel(id: String) = updateFixedChannels { channels ->
        channels.map { if (it.id == id) it.copy(isSelected = !it.isSelected) else it }
    }

    fun toggleAllFixedChannels() = updateFixedChannels { channels ->
        val selectAll = channels.any { !it.isSelected }
        channels.map { it.copy(isSelected = selectAll) }
    }

    fun saveFixedChannels(channels: List<FixedChannelBean>, onResult: (String?) -> Unit) =
        updateFixedChannels(onResult) { channels }

    private fun updateFixedChannels(
        onResult: ((String?) -> Unit)? = null,
        update: (List<FixedChannelBean>) -> List<FixedChannelBean>
    ) = viewModelScope.launch(channelIO) {
        val error = try {
            _fixedChannels.value = fixedChannelRepository.save(update(_fixedChannels.value))
            null
        } catch (e: Exception) {
            "固定渠道未保存，${e.message ?: "请检查配置文件权限"}"
        }
        if (onResult != null) {
            withContext(Dispatchers.Main) { onResult(error) }
        } else if (error != null) {
            insertMsg(error)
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

    private fun insertMsg(message: String) {
        insertMsg(LogMessageBean(message = message))
    }
    // endregion

    // region 配置读写
    fun loadReinforcementConfig() {
        viewModelScope.launch(Dispatchers.IO) {
            val infoBean = configRepository.loadReinforcementConfig()

            _apkProtectShellPath.emit(infoBean.apkProtectShellPath ?: "")
            _needApkProtectPath.emit(infoBean.needApkProtectPath ?: "")
            _baiduAKEY.emit(infoBean.baiduAKEY ?: "")
            _baiduSKEY.emit(infoBean.baiduSKEY ?: "")
        }
    }

    fun loadSignConfig() {
        viewModelScope.launch {
            val infoBean = withContext(Dispatchers.IO) {
                runCatching { configRepository.loadSignConfig() }
            }.getOrElse {
                insertMsg("读取签名配置失败，请重新配置签名工具")
                SignConfigBean()
            }

            _signTargetApkPath.emit(infoBean.signTargetApkPath ?: "")
            _signShellPath.emit(infoBean.signShellPath ?: "")
            _signV1State.emit(infoBean.isV1Sign)
            _signV2State.emit(infoBean.isV2Sign)
            _signV3State.emit(infoBean.isV3Sign)
            _signV4State.emit(infoBean.isV4Sign)

            withContext(Dispatchers.IO) {
                runCatching {
                    signHistoryRepository.load()
                    if (infoBean.strokePassword != null && infoBean.keyPassword != null) {
                        if (signHistoryRepository.importLegacy(infoBean)) {
                            configRepository.saveSignConfig(infoBean)
                        } else {
                            insertMsg("旧签名配置未迁移，请检查密钥库、密码及系统凭据库")
                        }
                    }
                }
            }.onFailure { insertMsg("读取或迁移签名历史失败，原有记录已保留") }
            if (lookupJob == null && keyStrokeFilePath.value.isBlank()) {
                val last = signHistory.value.firstOrNull()
                selectKeyStore(last?.path ?: infoBean.keyStrokeFilePath.orEmpty(), last)
            }
        }
    }

    fun loadVasDollyConfig() {
        viewModelScope.launch(channelIO) {
            val infoBean = runCatching { configRepository.loadVasDollyConfig() }.getOrElse {
                insertMsg("读取多渠道配置失败，请重新配置渠道工具")
                VasDollyConfigBean()
            }
            runCatching { fixedChannelRepository.load(infoBean.checkChannels.orEmpty()) }
                .onSuccess { _fixedChannels.value = it }
                .onFailure { insertMsg("读取固定渠道失败，${it.message}") }

            _baseApkPath.emit(infoBean.baseApkPath ?: "")
            _vasDollyJarPath.emit(infoBean.vasDollyJarPath ?: "")
            _mode.emit(infoBean.mode)
            _singleChannelName.emit(infoBean.singleChannelName ?: "")
            _channelArrays.emit(infoBean.channelArrays?.toMutableList() ?: mutableListOf())
            _channelFilePath.emit(infoBean.channelFilePath ?: "")
            _isFastMode.emit(infoBean.isFastMode)
            _isMultiThreaded.emit(infoBean.isMultiThreaded)
        }
    }

    fun saveReinforcementConfig() {
        configRepository.saveReinforcementConfig(buildReinforcementConfig())
    }

    fun saveVasDollyConfig() {
        configRepository.saveVasDollyConfig(buildVasDollyConfig())
    }

    private fun buildReinforcementConfig(): ReinforcementConfigBean {
        return ReinforcementConfigBean(
            apkProtectShellPath = apkProtectShellPath.value,
            needApkProtectPath = needApkProtectPath.value,
            baiduAKEY = baiduAKEY.value,
            baiduSKEY = baiduSKEY.value,
        )
    }

    private fun ApkSignRequest.toConfig(): SignConfigBean {
        return SignConfigBean(
            signTargetApkPath = signTargetApkPath,
            signShellPath = signShellPath,
            keyStrokeFilePath = keyStrokeFilePath,
            keyAlias = keyAlias,
            isV1Sign = isV1Sign,
            isV2Sign = isV2Sign,
            isV3Sign = isV3Sign,
            isV4Sign = isV4Sign
        )
    }

    private fun buildVasDollyConfig(): VasDollyConfigBean {
        return VasDollyConfigBean(
            baseApkPath = _baseApkPath.value,
            vasDollyJarPath = _vasDollyJarPath.value,
            mode = _mode.value,
            singleChannelName = _singleChannelName.value,
            channelArrays = _channelArrays.value,
            channelFilePath = _channelFilePath.value,
            isMultiThreaded = _isMultiThreaded.value,
            isFastMode = _isFastMode.value
        )
    }
    // endregion

    // region 检查表单
    fun checkInfo(): Pair<Boolean, String> {
        return if (traySettingsRepository.autoTransferEnabled.value) {
            checkAutomaticTransferInfo()
        } else {
            when (tabIndex.value) {
                0 -> checkReinforcementInfo()
                1 -> checkSignInfo()
                2 -> checkVasDollyInfo()
                else -> false to "未知任务类型"
            }
        }
    }

    private fun checkAutomaticTransferInfo(): Pair<Boolean, String> {
        val checks = listOf(
            "加固" to checkReinforcementInfo(),
            "签名" to checkSignInfo(requireTargetApk = false),
            "多渠道" to checkVasDollyInfo(requireBaseApk = false)
        )
        val failedCheck = checks.firstOrNull { (_, result) -> !result.first }
        return if (failedCheck == null) {
            true to ""
        } else {
            false to "${failedCheck.first}配置：${failedCheck.second.second}"
        }
    }

    fun checkReinforcementInfo(): Pair<Boolean, String> {
        if (apkProtectShellPath.value.isEmpty()) {
            return false to "加固脚本路径不能为空"
        }
        if (needApkProtectPath.value.isEmpty()) {
            return false to "待加固APK路径不能为空"
        }
        if (baiduAKEY.value.isEmpty()) {
            return false to "百度加固Akey不能为空"
        }
        if (baiduSKEY.value.isEmpty()) {
            return false to "百度加固Skey不能为空"
        }
        return true to ""
    }

    fun checkSignInfo(): Pair<Boolean, String> {
        return checkSignInfo(requireTargetApk = true)
    }

    private fun checkSignInfo(requireTargetApk: Boolean): Pair<Boolean, String> {
        if (requireTargetApk && signTargetApkPath.value.isEmpty()) {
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
        if (!signV1State.value && !signV2State.value && !signV3State.value && !signV4State.value) {
            return false to "至少需要开启一种签名版本"
        }
        return true to ""
    }

    fun checkVasDollyInfo(): Pair<Boolean, String> {
        return checkVasDollyInfo(requireBaseApk = true)
    }

    private fun checkVasDollyInfo(requireBaseApk: Boolean): Pair<Boolean, String> {
        if (requireBaseApk && baseApkPath.value.isEmpty()) {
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
                if (fixedChannels.value.none { it.isSelected }) {
                    return false to "请至少选择一个渠道"
                }
            }
        }
        return true to ""
    }
    // endregion

    // region 任务
    fun stopTask() {
        val runningTask = taskJob ?: return
        insertMsg("正在停止当前任务……")
        runningTask.cancel()
        commandRunner.stopCurrentProcess()
    }

    fun startTask() {
        if (taskJob?.isActive == true) {
            return
        }
        val automaticTransferEnabled = traySettingsRepository.autoTransferEnabled.value
        val tab = tabIndex.value
        // 固定本次任务的签名和渠道配置。后续编辑只影响下一次打包。
        val signing = buildApkSignRequest()
        val channels = buildVasDollyRequest()
        val expectedSha256 = selectedSha256
        taskJob = viewModelScope.launch(Dispatchers.IO) {
            _taskState.value = true
            try {
                when {
                    automaticTransferEnabled -> runAutomaticTransfer(signing, expectedSha256, channels)
                    tab == 0 -> {
                        saveReinforcementConfig()
                        reinforcementService.reinforce(buildReinforcementRequest(), ::insertMsg)
                    }
                    tab == 1 -> signAndRemember(signing, expectedSha256)
                    tab == 2 -> {
                        saveVasDollyConfig()
                        vasDollyService.putChannel(channels, ::insertMsg)
                    }
                    else -> insertMsg("未知任务类型")
                }
            } catch (_: CancellationException) {
                insertMsg("任务已停止")
            } finally {
                taskJob = null
                _taskState.value = false
            }
        }
    }

    private suspend fun signAndRemember(request: ApkSignRequest, expectedSha256: String?): ApkSignResult {
        val path = request.keyStrokeFilePath
        val sha256 = runCatching { keyStoreSha256(path) }.getOrElse {
            insertMsg("无法读取密钥库，请重新选择文件")
            return ApkSignResult(false)
        }
        if (expectedSha256 != null && sha256 != expectedSha256) {
            insertMsg("密钥库文件已变化，请重新选择文件后再签名")
            return ApkSignResult(false)
        }
        val result = apkSignerService.sign(request, ::insertMsg)
        currentCoroutineContext().ensureActive()
        if (!result.success) return result

        // 历史存储失败不应阻断已验签产物进入渠道步骤。
        runCatching {
            check(sha256 == keyStoreSha256(path))
            val saved = signHistoryRepository.remember(
                SignHistoryEntry(sha256, path, request.keyAlias),
                SignPasswords(request.strokePassword, request.keyPassword)
            )
            if (!saved) insertMsg("系统凭据库不可用，签名密码仅在本次运行期间有效")
        }.onFailure { insertMsg("签名成功，但未能保存签名历史") }
        runCatching { configRepository.saveSignConfig(request.toConfig()) }
            .onFailure { insertMsg("保存签名配置失败") }
        return result
    }

    private suspend fun runAutomaticTransfer(
        signing: ApkSignRequest, expectedSha256: String?, channels: VasDollyRequest
    ) {
        insertMsg("自动流转开始：加固 → 签名 → 多渠道")
        saveReinforcementConfig()
        saveVasDollyConfig()

        insertMsg("[1/3] 开始 APK 加固")
        val reinforcementResult = reinforcementService.reinforce(buildReinforcementRequest(), ::insertMsg)
        currentCoroutineContext().ensureActive()
        val reinforcedApkPath = reinforcementResult.outputApkPath
        if (!reinforcementResult.success || reinforcedApkPath == null) {
            insertMsg("自动流转已中断：APK 加固失败")
            return
        }

        _signTargetApkPath.emit(reinforcedApkPath)
        insertMsg("已传递到签名 APK：$reinforcedApkPath")

        insertMsg("[2/3] 开始 APK 签名及验证")
        val signResult = signAndRemember(signing.copy(signTargetApkPath = reinforcedApkPath), expectedSha256)
        currentCoroutineContext().ensureActive()
        val signedApkPath = signResult.outputApkPath
        if (!signResult.success || signedApkPath == null) {
            insertMsg("自动流转已中断：APK 签名或验证失败")
            return
        }

        _baseApkPath.emit(signedApkPath)
        saveVasDollyConfig()
        insertMsg("已传递到多渠道基准包：$signedApkPath")

        insertMsg("[3/3] 开始生成渠道包")
        val channelSuccess = vasDollyService.putChannel(channels.copy(baseApkPath = signedApkPath), ::insertMsg)
        currentCoroutineContext().ensureActive()
        if (!channelSuccess) {
            insertMsg("自动流转已中断：多渠道生成失败")
            return
        }

        insertMsg("自动流转全部完成")
    }

    fun getApkVerifyInfo() {
        if (!checkVasDollyCommandInfo()) {
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _taskState.emit(true)
            try {
                vasDollyService.getApkVerifyInfo(
                    vasDollyJarPath = vasDollyJarPath.value,
                    baseApkPath = baseApkPath.value,
                    log = ::insertMsg
                )
            } finally {
                _taskState.emit(false)
            }
        }
    }

    fun removeApkChannel() {
        if (!checkVasDollyCommandInfo()) {
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _taskState.emit(true)
            try {
                vasDollyService.removeApkChannel(
                    vasDollyJarPath = vasDollyJarPath.value,
                    baseApkPath = baseApkPath.value,
                    log = ::insertMsg
                )
            } finally {
                _taskState.emit(false)
            }
        }
    }

    fun getApkChannelInfo() {
        if (!checkVasDollyCommandInfo()) {
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _taskState.emit(true)
            try {
                vasDollyService.getApkChannelInfo(
                    vasDollyJarPath = vasDollyJarPath.value,
                    baseApkPath = baseApkPath.value,
                    log = ::insertMsg
                )
            } finally {
                _taskState.emit(false)
            }
        }
    }

    private fun checkVasDollyCommandInfo(): Boolean {
        if (baseApkPath.value.isEmpty() || vasDollyJarPath.value.isEmpty()) {
            insertMsg("基准包 或 VasDolly Jar 不能为空")
            return false
        }
        return true
    }

    private fun buildApkSignRequest(): ApkSignRequest {
        // 将分散的页面状态收敛成签名服务的稳定入参，避免 service 直接依赖 StateFlow。
        return ApkSignRequest(
            signTargetApkPath = signTargetApkPath.value,
            signShellPath = signShellPath.value,
            keyStrokeFilePath = keyStrokeFilePath.value,
            strokePassword = strokePassword.value,
            keyAlias = keyAlias.value,
            keyPassword = keyPassword.value,
            isV1Sign = signV1State.value,
            isV2Sign = signV2State.value,
            isV3Sign = signV3State.value,
            isV4Sign = signV4State.value
        )
    }

    private fun buildReinforcementRequest(): ReinforcementRequest {
        return ReinforcementRequest(
            apkProtectShellPath = apkProtectShellPath.value,
            needApkProtectPath = needApkProtectPath.value,
            akey = baiduAKEY.value,
            skey = baiduSKEY.value
        )
    }

    private fun buildVasDollyRequest(): VasDollyRequest {
        // 将当前渠道生成表单快照交给 VasDollyService，命令拼装细节不留在 ViewModel。
        return VasDollyRequest(
            baseApkPath = baseApkPath.value,
            vasDollyJarPath = vasDollyJarPath.value,
            mode = mode.value,
            singleChannelName = singleChannelName.value,
            channelArrays = channelArrays.value.toList(),
            channelFilePath = channelFilePath.value,
            checkChannels = selectedChannelValues,
            isFastMode = isFastMode.value,
            isMultiThreaded = isMultiThreaded.value
        )
    }
    // endregion
}
