import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bean.LogMessageBean
import bean.ReinforcementConfigBean
import bean.SignConfigBean
import bean.VasDollyConfigBean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import service.ApkSignRequest
import service.ApkSignerService
import service.ConfigRepository
import service.ReinforcementRequest
import service.ReinforcementService
import service.VasDollyRequest
import service.VasDollyService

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
    private val vasDollyService: VasDollyService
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
    private val _isMultiThreaded = MutableStateFlow(false)
    val isMultiThreaded: StateFlow<Boolean> = _isMultiThreaded

    private val _isFastMode = MutableStateFlow(false)
    val isFastMode: StateFlow<Boolean> = _isFastMode

    private val _channelFilePath = MutableStateFlow("")
    val channelFilePath: StateFlow<String> = _channelFilePath

    private val _channelArrays = MutableStateFlow<MutableList<String>>(mutableListOf())
    val channelArrays: StateFlow<MutableList<String>> = _channelArrays

    private val _checkChannels = MutableStateFlow<List<String>>(mutableListOf())
    val checkChannels: StateFlow<List<String>> = _checkChannels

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

    fun upCheckChannels(list: List<String>) {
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
        viewModelScope.launch(Dispatchers.IO) {
            val infoBean = configRepository.loadSignConfig()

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
        viewModelScope.launch(Dispatchers.IO) {
            val infoBean = configRepository.loadVasDollyConfig()

            _baseApkPath.emit(infoBean.baseApkPath ?: "")
            _vasDollyJarPath.emit(infoBean.vasDollyJarPath ?: "")
            _checkChannels.emit(infoBean.checkChannels ?: listOf())
            _mode.emit(infoBean.mode)
            _singleChannelName.emit(infoBean.singleChannelName ?: "")
            _channelArrays.emit(infoBean.channelArrays?.toMutableList() ?: mutableListOf())
            _channelFilePath.emit(infoBean.channelFilePath ?: "")
            _isFastMode.emit(infoBean.isFastMode)
            _isMultiThreaded.emit(infoBean.isMultiThreaded)
        }
    }

    fun saveSignConfig() {
        configRepository.saveSignConfig(buildSignConfig())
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

    private fun buildSignConfig(): SignConfigBean {
        return SignConfigBean(
            signTargetApkPath = _signTargetApkPath.value,
            signShellPath = _signShellPath.value,
            keyStrokeFilePath = _keyStrokeFilePath.value,
            strokePassword = _strokePassword.value,
            keyAlias = _keyAlias.value,
            keyPassword = _keyPassword.value,
            isV1Sign = signV1State.value,
            isV2Sign = signV2State.value,
            isV3Sign = signV3State.value,
            isV4Sign = signV4State.value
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
            checkChannels = _checkChannels.value,
            isMultiThreaded = _isMultiThreaded.value,
            isFastMode = _isFastMode.value
        )
    }
    // endregion

    // region 检查表单
    fun checkInfo(): Pair<Boolean, String> {
        return when (tabIndex.value) {
            0 -> checkReinforcementInfo()
            1 -> checkSignInfo()
            2 -> checkVasDollyInfo()
            else -> false to "未知任务类型"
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
            try {
                when (tabIndex.value) {
                    0 -> {
                        saveReinforcementConfig()
                        reinforcementService.reinforce(buildReinforcementRequest(), ::insertMsg)
                    }
                    1 -> {
                        saveSignConfig()
                        apkSignerService.sign(buildApkSignRequest(), ::insertMsg)
                    }
                    2 -> {
                        saveVasDollyConfig()
                        vasDollyService.putChannel(buildVasDollyRequest(), ::insertMsg)
                    }
                    else -> insertMsg("未知任务类型")
                }
            } finally {
                taskJob = null
                _taskState.emit(false)
            }
        }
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
            channelArrays = channelArrays.value,
            channelFilePath = channelFilePath.value,
            checkChannels = checkChannels.value,
            isFastMode = isFastMode.value,
            isMultiThreaded = isMultiThreaded.value
        )
    }
    // endregion
}
