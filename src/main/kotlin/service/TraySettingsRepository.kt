package service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.prefs.Preferences

/**
 * 保存托盘菜单中的轻量应用偏好。
 *
 * Preferences 会使用当前操作系统提供的用户级持久化存储，因此应用重启后仍可恢复开关状态。
 */
class TraySettingsRepository(
    private val preferences: Preferences = Preferences.userRoot().node(PREFERENCES_NODE)
) {

    private val _autoTransferEnabled = MutableStateFlow(loadAutoTransferEnabled())
    val autoTransferEnabled: StateFlow<Boolean> = _autoTransferEnabled.asStateFlow()

    fun loadAutoTransferEnabled(): Boolean {
        return preferences.getBoolean(AUTO_TRANSFER_ENABLED_KEY, false)
    }

    fun saveAutoTransferEnabled(enabled: Boolean) {
        preferences.putBoolean(AUTO_TRANSFER_ENABLED_KEY, enabled)
        preferences.flush()
        _autoTransferEnabled.value = enabled
    }

    private companion object {
        const val PREFERENCES_NODE = "/com/toowhite/tool"
        const val AUTO_TRANSFER_ENABLED_KEY = "auto_transfer_enabled"
    }
}
