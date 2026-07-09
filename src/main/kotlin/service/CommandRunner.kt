package service

import java.io.IOException

/**
 * 外部命令执行结果。
 */
data class CommandResult(
    val exitCode: Int,
    val output: String
) {
    val isSuccess: Boolean = exitCode == 0
}

/**
 * 统一封装 ProcessBuilder，避免业务服务重复处理命令日志、输出读取和退出码。
 */
class CommandRunner {

    /**
     * 同步执行命令，并将标准错误合并到标准输出，便于日志区完整展示命令反馈。
     */
    @Throws(IOException::class, InterruptedException::class)
    fun run(command: List<String>, tag: String): CommandResult {
        val processBuilder = ProcessBuilder(command)

        println("$tag CMD:${processBuilder.command().joinToString(" ")}")

        processBuilder.redirectErrorStream(true)

        val process = processBuilder.start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exitCode = process.waitFor()

        return CommandResult(exitCode = exitCode, output = output)
    }
}
