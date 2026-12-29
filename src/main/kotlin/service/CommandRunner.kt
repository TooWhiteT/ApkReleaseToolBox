package service

import java.io.IOException
import java.util.concurrent.atomic.AtomicReference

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

    private val activeProcess = AtomicReference<Process?>(null)

    /**
     * 同步执行命令，将标准错误合并到标准输出，并逐行转发实时输出。
     */
    @Throws(IOException::class, InterruptedException::class)
    fun run(
        command: List<String>,
        tag: String,
        stdinLines: List<String> = emptyList(),
        onOutput: (String) -> Unit = {}
    ): CommandResult {
        val processBuilder = ProcessBuilder(command)

        println("$tag CMD:${processBuilder.command().joinToString(" ")}")
        onOutput("$tag 执行命令:${processBuilder.command().joinToString(" ")}")

        processBuilder.redirectErrorStream(true)

        val process = processBuilder.start()
        activeProcess.set(process)
        return try {
            if (stdinLines.isNotEmpty()) {
                process.outputStream.bufferedWriter().use { writer ->
                    stdinLines.forEach { line ->
                        writer.write(line)
                        writer.newLine()
                    }
                }
            }
            val output = StringBuilder()
            process.inputStream.bufferedReader().use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    output.appendLine(line)
                    onOutput(line)
                }
            }
            val exitCode = process.waitFor()
            CommandResult(exitCode = exitCode, output = output.toString())
        } finally {
            if (process.isAlive) process.destroyForcibly()
            activeProcess.compareAndSet(process, null)
        }
    }

    /** 终止当前正在执行的外部命令。返回 false 表示当前没有活动进程。 */
    fun stopCurrentProcess(): Boolean {
        val process = activeProcess.getAndSet(null) ?: return false
        val descendants = process.descendants().toList().asReversed()
        descendants.forEach { it.destroy() }
        process.destroy()
        descendants.filter { it.isAlive }.forEach { it.destroyForcibly() }
        if (process.isAlive) {
            process.destroyForcibly()
        }
        return true
    }
}
