import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bean.LogMessageBean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class UiViewModel : ViewModel() {

    // region 签名相关
    private val _signTargetApkPath = MutableStateFlow("")
    val signTargetApkPath: StateFlow<String> = _signTargetApkPath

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
    // endregion reg

}