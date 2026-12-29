package service

import Constant
import bean.ReinforcementConfigBean
import bean.SignConfigBean
import bean.VasDollyConfigBean
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

/** 在同一目录写完临时文件再替换，避免中途失败损坏原配置。 */
internal fun File.writeTextAtomically(content: String) {
    val target = toPath().toAbsolutePath()
    Files.createDirectories(target.parent)
    val temp = Files.createTempFile(target.parent, name, ".tmp")
    try {
        Files.writeString(temp, content)
        try {
            Files.move(temp, target, REPLACE_EXISTING, ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temp, target, REPLACE_EXISTING)
        }
    } finally {
        Files.deleteIfExists(temp)
    }
}

/**
 * 管理本地配置文件的读写和 JSON 序列化。
 *
 * UI 层只关心配置对象，具体文件路径、文件创建和 JSON 编解码都封装在这里。
 */
class ConfigRepository(
    private val signPath: String = Constant.signConfigFilePath,
    private val reinforcementPath: String = Constant.reinforcementConfigFilePath,
    private val vasDollyPath: String = Constant.vasDollyConfigFilePath
) {

    fun loadReinforcementConfig(): ReinforcementConfigBean {
        return Json.decodeFromString(readFile(reinforcementPath))
    }

    fun loadSignConfig(): SignConfigBean {
        return Json.decodeFromString(readFile(signPath))
    }

    fun loadVasDollyConfig(): VasDollyConfigBean {
        return Json.decodeFromString(readFile(vasDollyPath))
    }

    fun saveReinforcementConfig(config: ReinforcementConfigBean) {
        writeFile(reinforcementPath, Json.encodeToString(config))
    }

    fun saveSignConfig(config: SignConfigBean) {
        // 密码字段只用于兼容旧配置，新记录由系统凭据库保存。
        writeFile(signPath, Json.encodeToString(config.copy(strokePassword = null, keyPassword = null)))
    }

    fun saveVasDollyConfig(config: VasDollyConfigBean) {
        writeFile(vasDollyPath, Json.encodeToString(config))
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
