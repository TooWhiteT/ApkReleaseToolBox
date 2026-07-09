package service

import java.io.IOException

data class CommandResult(
    val exitCode: Int,
    val output: String
) {
    val isSuccess: Boolean = exitCode == 0
}

class CommandRunner {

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
