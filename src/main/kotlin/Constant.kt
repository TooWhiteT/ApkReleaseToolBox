import utils.isMac

/**
 * 常量
 */
object Constant {

    val SignConfigFileName: String = ".sign_config.json"

    val VasDollyConfigFileName: String = ".vasdolly_config.json"

    val MACOS_CONFIG_PATH: String = "/Users/Shared/"

    val WINDOW_CONFIG_PATH: String = "C:\\Users\\"

    val signConfigFilePath: String
        private set
        get() {
            return if (isMac()) {
                MACOS_CONFIG_PATH
            } else {
                WINDOW_CONFIG_PATH
            } + SignConfigFileName
        }

    val vasDollyConfigFilePath: String
        private set
        get() {
            return if (isMac()) {
                MACOS_CONFIG_PATH
            } else {
                WINDOW_CONFIG_PATH
            } + VasDollyConfigFileName
        }
}