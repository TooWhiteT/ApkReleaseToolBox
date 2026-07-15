package service

import Constant
import bean.ReinforcementConfigBean
import bean.SignConfigBean
import bean.VasDollyConfigBean
import kotlinx.serialization.json.Json
import java.io.File

/**
 * 管理本地配置文件的读写和 JSON 序列化。
 *
 * UI 层只关心配置对象，具体文件路径、文件创建和 JSON 编解码都封装在这里。
 */
class ConfigRepository {

    fun loadReinforcementConfig(): ReinforcementConfigBean {
        return Json.decodeFromString(readFile(Constant.reinforcementConfigFilePath))
    }

    fun loadSignConfig(): SignConfigBean {
        return Json.decodeFromString(readFile(Constant.signConfigFilePath))
    }

    fun loadVasDollyConfig(): VasDollyConfigBean {
        return Json.decodeFromString(readFile(Constant.vasDollyConfigFilePath))
    }

    fun saveReinforcementConfig(config: ReinforcementConfigBean) {
        writeFile(Constant.reinforcementConfigFilePath, Json.encodeToString(config))
    }

    fun saveSignConfig(config: SignConfigBean) {
        writeFile(Constant.signConfigFilePath, Json.encodeToString(config))
    }

    fun saveVasDollyConfig(config: VasDollyConfigBean) {
        writeFile(Constant.vasDollyConfigFilePath, Json.encodeToString(config))
    }

    private fun readFile(filePath: String): String {
        val file = File(filePath)
        if (!file.exists()) {
            // 首次启动时配置文件可能不存在，写入空 JSON 以满足 kotlinx.serialization 解码。
            file.parentFile?.mkdirs()
            file.createNewFile()
            file.writeText("{}")
        }
        return file.readText(Charsets.UTF_8)
    }

    private fun writeFile(filePath: String, content: String) {
        val file = File(filePath)
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            file.createNewFile()
        }
        file.writeText(content, Charsets.UTF_8)
    }
}
