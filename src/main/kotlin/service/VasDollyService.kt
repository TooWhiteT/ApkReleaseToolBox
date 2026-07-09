package service

import java.io.File
import java.io.IOException

data class VasDollyRequest(
    val baseApkPath: String,
    val vasDollyJarPath: String,
    val mode: Int,
    val singleChannelName: String,
    val channelArrays: List<String>,
    val channelFilePath: String,
    val checkChannels: List<String>,
    val isFastMode: Boolean,
    val isMultiThreaded: Boolean
)

class VasDollyService(
    private val commandRunner: CommandRunner
) {

    fun putChannel(request: VasDollyRequest, log: (String) -> Unit): Boolean {
        val execRes = runVasDollyCommand(buildPutCommand(request), log)
        if (execRes) {
            log("多渠道生成脚本执行成功")
        } else {
            log("多渠道生成脚本执行失败")
        }
        log("多渠道生成Task 执行完毕")
        return execRes
    }

    fun getApkVerifyInfo(vasDollyJarPath: String, baseApkPath: String, log: (String) -> Unit): Boolean {
        return runVasDollyCommand(
            listOf("java", "-jar", vasDollyJarPath, "get", "-s", baseApkPath),
            log
        )
    }

    fun removeApkChannel(vasDollyJarPath: String, baseApkPath: String, log: (String) -> Unit): Boolean {
        return runVasDollyCommand(
            listOf("java", "-jar", vasDollyJarPath, "remove", "-c", baseApkPath),
            log
        )
    }

    fun getApkChannelInfo(vasDollyJarPath: String, baseApkPath: String, log: (String) -> Unit): Boolean {
        return runVasDollyCommand(
            listOf("java", "-jar", vasDollyJarPath, "get", "-c", baseApkPath),
            log
        )
    }

    private fun buildPutCommand(request: VasDollyRequest): List<String> {
        val command = mutableListOf(
            "java",
            "-jar",
            request.vasDollyJarPath,
            "put"
        )

        when (request.mode) {
            0 -> {
                command.add("-c")
                command.add(request.singleChannelName)
                command.add(request.baseApkPath)
                command.add(request.baseApkPath)
            }
            1 -> {
                command.add(if (request.isMultiThreaded) "-mtc" else "-c")
                command.add(request.channelArrays.joinToString(","))
                if (request.isFastMode) {
                    command.add("-f")
                }
                command.add(request.baseApkPath)
                command.add(File(request.baseApkPath).parent)
            }
            2 -> {
                command.add(if (request.isMultiThreaded) "-mtc" else "-c")
                command.add(request.channelFilePath)
                if (request.isFastMode) {
                    command.add("-f")
                }
                command.add(request.baseApkPath)
                command.add(File(request.baseApkPath).parent)
            }
            3 -> {
                command.add(if (request.isMultiThreaded) "-mtc" else "-c")
                command.add(request.checkChannels.joinToString(","))
                if (request.isFastMode) {
                    command.add("-f")
                }
                command.add(request.baseApkPath)
                command.add(File(request.baseApkPath).parent)
            }
        }

        return command
    }

    private fun runVasDollyCommand(command: List<String>, log: (String) -> Unit): Boolean {
        return try {
            val result = commandRunner.run(command, "VasDollyTask")
            log("VasDolly输出${result.output}")
            if (result.isSuccess) {
                log("VasDolly 命令执行成功！")
                true
            } else {
                log("VasDolly 命令执行失败！错误代码：${result.exitCode}")
                false
            }
        } catch (e: IOException) {
            e.printStackTrace()
            log("VasDolly Error: ${e.message}")
            false
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            log("VasDolly Error: ${e.message}")
            false
        }
    }
}
