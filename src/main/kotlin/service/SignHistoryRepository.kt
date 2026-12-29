package service

import bean.SignConfigBean
import com.github.javakeyring.Keyring
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey

/** 同一个密钥库可以包含多个私钥。路径仅用于下次定位文件。 */
@Serializable
data class SignHistoryEntry(val fileSha256: String, val path: String, val alias: String) {
    val credentialId: String
        get() = MessageDigest.getInstance("SHA-256").digest("$fileSha256:$alias".toByteArray()).toHexString()
}

@Serializable
class SignPasswords(val storePassword: String, val keyPassword: String)

interface SignPasswordStore {
    fun read(id: String): SignPasswords
    fun write(id: String, passwords: SignPasswords)
}

private object SystemSignPasswordStore : SignPasswordStore {
    private const val SERVICE = "com.toowhite.tool.apk-signing"

    override fun read(id: String): SignPasswords = Keyring.create().use {
        Json.decodeFromString(it.getPassword(SERVICE, id))
    }

    override fun write(id: String, passwords: SignPasswords) = Keyring.create().use {
        it.setPassword(SERVICE, id, Json.encodeToString(passwords))
    }
}

/** 在 IO 线程上读取文件内容，不依赖路径、文件名或修改时间。 */
fun keyStoreSha256(path: String): String {
    val file = File(path)
    if (!file.isFile || file.length() == 0L) throw IOException("密钥库文件不存在或为空")
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val size = input.read(buffer)
            if (size < 0) break
            digest.update(buffer, 0, size)
        }
    }
    return digest.digest().toHexString()
}

/** JSON 只存文件指纹、路径和别名。每次签名验证通过后将对应记录排到最前。 */
class SignHistoryRepository(
    private val file: File = File(System.getProperty("user.home"), ".apk-release-toolbox/sign_history.json"),
    private val passwordStore: SignPasswordStore = SystemSignPasswordStore
) {
    private val _entries = MutableStateFlow<List<SignHistoryEntry>>(emptyList())
    val entries = _entries.asStateFlow()
    private val sessionPasswords = mutableMapOf<String, SignPasswords>()
    private var loaded = false

    @Synchronized
    fun load(): List<SignHistoryEntry> {
        if (!loaded) {
            if (file.exists()) _entries.value = Json.decodeFromString(file.readText())
            loaded = true
        }
        return _entries.value
    }

    @Synchronized
    fun match(sha256: String, path: String, alias: String? = null): SignHistoryEntry? {
        val entries = load()
        val match = entries.firstOrNull { it.fileSha256 == sha256 && (alias == null || it.alias == alias) }
            ?: return null
        if (path != match.path) {
            // 文件移动时同步更新该库下的所有别名，不创建副本。
            save(entries.map { if (it.fileSha256 == sha256) it.copy(path = path) else it })
        }
        return match.copy(path = path)
    }

    @Synchronized
    fun passwords(entry: SignHistoryEntry): SignPasswords? {
        val id = entry.credentialId
        return sessionPasswords[id] ?: runCatching { passwordStore.read(id) }.getOrNull()
    }

    /** 系统凭据库不可用时仅在本次会话记住密码，仍允许按文件和别名切换。 */
    @Synchronized
    fun remember(entry: SignHistoryEntry, passwords: SignPasswords): Boolean {
        val others = load().filterNot { it.fileSha256 == entry.fileSha256 && it.alias == entry.alias }
        val id = entry.credentialId
        val stored = runCatching { passwordStore.write(id, passwords) }.isSuccess
        if (stored) sessionPasswords.remove(id) else sessionPasswords[id] = passwords
        save(listOf(entry) + others.map { if (it.fileSha256 == entry.fileSha256) it.copy(path = entry.path) else it })
        return stored
    }

    // 旧版在执行命令前就写入密码，先确认能解锁对应的私钥才迁移。
    fun importLegacy(config: SignConfigBean): Boolean {
        val path = config.keyStrokeFilePath ?: return false
        val alias = config.keyAlias ?: return false
        val storePassword = config.strokePassword ?: return false
        val keyPassword = config.keyPassword ?: return false
        val valid = runCatching {
            KeyStore.getInstance(File(path), storePassword.toCharArray())
                .getKey(alias, keyPassword.toCharArray()) is PrivateKey
        }.getOrDefault(false)
        if (!valid) return false
        val entry = SignHistoryEntry(keyStoreSha256(path), path, alias)
        return remember(entry, SignPasswords(storePassword, keyPassword))
    }

    private fun save(entries: List<SignHistoryEntry>) {
        if (_entries.value == entries) return
        val target = file.toPath().toAbsolutePath()
        Files.createDirectories(target.parent)
        val temp = Files.createTempFile(target.parent, "sign_history", ".tmp")
        try {
            Files.writeString(temp, Json.encodeToString(entries))
            try {
                Files.move(temp, target, REPLACE_EXISTING, ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temp, target, REPLACE_EXISTING)
            }
            _entries.value = entries
        } finally {
            Files.deleteIfExists(temp)
        }
    }
}
