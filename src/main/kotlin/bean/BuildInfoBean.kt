package bean

import kotlinx.serialization.Serializable

@Serializable
data class BuildInfoBean(

    var baseApkPath: String? = null,

    var copyApkPath: String? = null,

    var buildToolPath: String? = null,

    var projectPath: String? = null,

    var keyStrokePath: String? = null,

    var keyPassword: String? = null
)
