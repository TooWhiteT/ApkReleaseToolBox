import service.*
import kotlin.io.path.createTempDirectory
import kotlin.test.*

internal class TestPasswordStore : SignPasswordStore {
    private val data = mutableMapOf<String, SignPasswords>()
    override fun read(id: String) = data.getValue(id)
    override fun write(id: String, passwords: SignPasswords) {
        data[id] = passwords
    }
}

class SignHistoryTest {
    private val folder = createTempDirectory("sign-history").toFile()
    private val index = folder.resolve("sign_history.json")
    private val store = TestPasswordStore()
    private val history = SignHistoryRepository(index, store)

    @AfterTest
    fun cleanUp() {
        folder.deleteRecursively()
    }

    @Test
    fun fileContentIdentifiesTheStoreAndAliasesHaveIndependentPasswords() {
        val file = folder.resolve("a.jks").apply { writeText("abc") }
        val sha = keyStoreSha256(file.path)
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", sha)
        val first = SignHistoryEntry(sha, file.path, "first")
        val second = first.copy(alias = "second")
        history.remember(first, SignPasswords("store-secret", "first-secret"))
        history.remember(second, SignPasswords("store-secret", "second-secret"))
        history.remember(first, SignPasswords("store-secret", "new-secret"))
        assertEquals(listOf(first, second), history.entries.value)
        val copy = file.copyTo(folder.resolve("other.keystore"))
        assertEquals(first.copy(path = copy.path), history.match(keyStoreSha256(copy.path), copy.path))
        assertTrue(history.entries.value.all { it.path == copy.path })
        val reloaded = SignHistoryRepository(index, store)
        assertEquals(history.entries.value, reloaded.load())
        val selected = assertNotNull(reloaded.match(sha, copy.path, "second"))
        assertEquals("second-secret", reloaded.passwords(selected)?.keyPassword)
        assertEquals("new-secret", reloaded.passwords(first)?.keyPassword)
        val json = index.readText()
        assertFalse(json.contains("secret") || json.contains("password", ignoreCase = true))
        assertFalse(json.contains("package") || json.contains("isV"))
        file.writeText("xyz")
        assertNull(reloaded.match(keyStoreSha256(file.path), file.path))
        assertEquals(2, reloaded.entries.value.size)
    }

    @Test
    fun unavailableKeyringKeepsSecretsOnlyForTheSession() {
        val unavailable = object : SignPasswordStore {
            override fun read(id: String): SignPasswords = error("locked")
            override fun write(id: String, passwords: SignPasswords): Unit = error("locked")
        }
        val session = SignHistoryRepository(index, unavailable)
        val entry = SignHistoryEntry("sha", "key.jks", "release")
        assertFalse(session.remember(entry, SignPasswords("temporary-store", "temporary-key")))
        assertEquals("temporary-key", session.passwords(entry)?.keyPassword)
        assertFalse(index.readText().contains("temporary"))
        val restarted = SignHistoryRepository(index, unavailable)
        assertEquals(entry, restarted.load().single())
        assertNull(restarted.passwords(entry))
    }

    @Test
    fun corruptedHistoryIsNotOverwritten() {
        index.writeText("[broken")
        assertFails { history.remember(SignHistoryEntry("hash", "key.jks", "alias"), SignPasswords("s", "k")) }
        assertEquals("[broken", index.readText())
    }
}
