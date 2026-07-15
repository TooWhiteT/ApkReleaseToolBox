import utils.isMac

/**
 * 常量
 */
object Constant {

    private val ReinforcementConfigFileName: String = ".reinforcement_config.json"

    private val SignConfigFileName: String = ".sign_config.json"

    private val VasDollyConfigFileName: String = ".vasdolly_config.json"

    private val MACOS_CONFIG_PATH: String = "/Users/Shared/"

    private val WINDOW_CONFIG_PATH: String = "C:\\Users\\"

    var signConfigFilePath: String = ""
        private set
        get() {
            return if (isMac()) {
                MACOS_CONFIG_PATH
            } else {
                WINDOW_CONFIG_PATH
            } + SignConfigFileName
        }

    var reinforcementConfigFilePath: String = ""
        private set
        get() {
            return if (isMac()) {
                MACOS_CONFIG_PATH
            } else {
                WINDOW_CONFIG_PATH
            } + ReinforcementConfigFileName
        }

    var vasDollyConfigFilePath: String = ""
        private set
        get() {
            return if (isMac()) {
                MACOS_CONFIG_PATH
            } else {
                WINDOW_CONFIG_PATH
            } + VasDollyConfigFileName
        }
}