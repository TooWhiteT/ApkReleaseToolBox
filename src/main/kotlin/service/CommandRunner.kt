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
     * 同步执行命令，将标准错误合并到标准输出，并逐行转发实时输出。
     */
    @Throws(IOException::class, InterruptedException::class)
    fun run(
        command: List<String>,
        tag: String,
        onOutput: (String) -> Unit = {}
    ): CommandResult {
        val processBuilder = ProcessBuilder(command)

        println("$tag CMD:${processBuilder.command().joinToString(" ")}")
        onOutput("$tag 执行命令:${processBuilder.command().joinToString(" ")}")

        processBuilder.redirectErrorStream(true)

        val process = processBuilder.start()
        val output = StringBuilder()
        process.inputStream.bufferedReader().use { reader ->
            while (true) {
                val line = reader.readLine() ?: break
                output.appendLine(line)
                onOutput(line)
            }
        }
        val exitCode = process.waitFor()

        return CommandResult(exitCode = exitCode, output = output.toString())
    }
}
