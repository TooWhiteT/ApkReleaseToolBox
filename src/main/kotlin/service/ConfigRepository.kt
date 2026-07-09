package service

import Constant
import bean.SignConfigBean
import bean.VasDollyConfigBean
import kotlinx.serialization.json.Json
import java.io.File

class ConfigRepository {

    fun loadSignConfig(): SignConfigBean {
        return Json.decodeFromString(readFile(Constant.signConfigFilePath))
    }

    fun loadVasDollyConfig(): VasDollyConfigBean {
        return Json.decodeFromString(readFile(Constant.vasDollyConfigFilePath))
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
