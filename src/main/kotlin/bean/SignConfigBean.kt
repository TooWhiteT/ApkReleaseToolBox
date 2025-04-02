package bean

import kotlinx.serialization.Serializable

// 签名信息
@Serializable
data class SignConfigBean(

    /**
     * 签名目标 apk 路径
     */
    var signTargetApkPath: String? = null,

    /**
     * 签名脚本路径
     */
    var signShellPath: String? = null,

    /**
     * keyStroke 文件路径
     */
    var keyStrokeFilePath: String? = null,

    /**
     * stroke 密码
     */
    var strokePassword: String? = null,

    /**
     * key 别名
     */
    var keyAlias: String? = null,

    /**
     * key 密码
     */
    var keyPassword: String? = null,

    /**
     * 是否开启 V1
     */
    var isV1Sign: Boolean = false,

    /**
     * 是否开启 V2
     */
    var isV2Sign: Boolean = false,

    /**
     * 是否开启 V3
     */
    var isV3Sign: Boolean = false,

    /**
     * 是否开启 V4
     */
    var isV4Sign: Boolean = false,
)
