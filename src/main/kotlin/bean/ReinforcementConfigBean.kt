package bean

import kotlinx.serialization.Serializable

/** APK 加固配置。 */
@Serializable
data class ReinforcementConfigBean(
    /** 加固命令或脚本路径。 */
    val apkProtectShellPath: String? = null,
    /** 待加固 APK 路径。 */
    val needApkProtectPath: String? = null,

    val baiduAKEY: String? = null,

    val baiduSKEY: String? = null,
)
