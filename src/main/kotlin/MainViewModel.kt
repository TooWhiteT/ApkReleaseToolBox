import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bean.LogMessageBean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {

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
            return false to "BuildTool路径不能为空"
        }
        if (keyStrokePath.value.isEmpty()) {
            return false to "KeyStroke路径不能为空"
        }
        if (keyPassword.value.isEmpty()) {
            return false to "KeyPassword不能为空"
        }
        return true to ""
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
}