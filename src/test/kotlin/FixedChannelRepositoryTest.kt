import bean.FixedChannelBean
import service.FixedChannelRepository
import kotlin.io.path.createTempDirectory
import kotlin.test.*

class FixedChannelRepositoryTest {
    private val folder = createTempDirectory("fixed-channels").toFile()
    private val file = folder.resolve("config/fixed_channels.json")
    private val repository = FixedChannelRepository(file)

    @AfterTest
    fun cleanup() {
        folder.deleteRecursively()
    }

    @Test
    fun legacySelectionsOnlyApplyOnFirstUseAndAnEmptyListStaysEmpty() {
        val previous = listOf("bg_and_huawei", "bg_and_douyin", "unknown")
        val initial = repository.load(previous)
        assertEquals(10, initial.size)
        assertEquals(listOf("华为", "抖音"), initial.filter { it.isSelected }.map { it.name })
        assertEquals(initial, FixedChannelRepository(file).load(emptyList()))
        repository.save(emptyList())
        assertTrue(FixedChannelRepository(file).load(previous).isEmpty())
        repository.save(FixedChannelBean.defaults)
        assertEquals(FixedChannelBean.defaults, FixedChannelRepository(file).load(previous))
    }

    @Test
    fun changesKeepTheIdAndSelectionAndRejectInvalidRowsBeforeWriting() {
        val original = repository.load(listOf("bg_and_huawei")).single { it.isSelected }
        val edited = original.copy(name = " 新名字 ", value = " release_hw ")
        repository.save(listOf(edited))
        val expected = original.copy(name = "新名字", value = "release_hw")
        assertEquals(expected, FixedChannelRepository(file).load(emptyList()).single())
        val json = file.readText()
        listOf(
            edited.copy(id = "new", name = " ", value = "other"),
            edited.copy(id = "new", value = "  "),
            edited.copy(id = "new", value = "release_hw "),
            edited.copy(id = "new", value = "one,two"),
            edited.copy(id = "new", value = "one\ntwo"),
            edited.copy(id = "new", value = "one/two"),
            edited.copy(value = "other")
        ).forEach { invalid ->
            assertFailsWith<IllegalArgumentException> { repository.save(listOf(edited, invalid)) }
            assertEquals(json, file.readText())
        }
    }
}
