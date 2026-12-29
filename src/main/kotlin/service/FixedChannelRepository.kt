package service

import bean.FixedChannelBean
import bean.inputError
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
private data class FixedChannelConfig(val channels: List<FixedChannelBean>)

class FixedChannelRepository(
    private val file: File = File(System.getProperty("user.home"), ".apk-release-toolbox/fixed_channels.json")
) {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    /** 只在首次初始化时迁移旧勾选项，已经保存的空列表也必须保留。 */
    fun load(legacyValues: List<String>): List<FixedChannelBean> {
        if (!file.exists()) {
            return save(FixedChannelBean.defaults.map { it.copy(isSelected = it.value in legacyValues) })
        }
        return normalize(json.decodeFromString<FixedChannelConfig>(file.readText()).channels)
    }

    fun save(channels: List<FixedChannelBean>): List<FixedChannelBean> {
        val normalized = normalize(channels)
        file.writeTextAtomically(json.encodeToString(FixedChannelConfig(normalized)))
        return normalized
    }

    private fun normalize(channels: List<FixedChannelBean>): List<FixedChannelBean> {
        channels.inputError()?.let { throw IllegalArgumentException(it.message) }
        return channels.map { it.copy(name = it.name.trim(), value = it.value.trim()) }
    }
}
