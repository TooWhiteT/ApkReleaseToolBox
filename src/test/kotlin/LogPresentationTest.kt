import bean.LogMessageBean
import components.copyText
import components.displayMessage
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class LogPresentationTest {
    @Test
    fun credentialCommandsStayOutOfTheConsoleAndClipboard() {
        val commands = listOf(
            "加固输出: ReinforcementTask 执行命令: tool -akey=example-a -skey=example-b -i=input.apk",
            "签名输出: SignTask 执行命令: signer --ks-pass pass:example one --key-pass pass:example two"
        )
        val error = "签名失败！错误代码：1"
        val entries = (commands + error).map { LogMessageBean(it) }
        commands.forEach { assertFalse(displayMessage(it).contains("example")) }
        val text = copyText(entries)
        assertFalse(text.contains("example"))
        assertContains(text, error)
        assertEquals(commands, entries.take(2).map { it.message })
    }
}
