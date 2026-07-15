package service

import java.io.File
import java.io.IOException

/**
 * VasDolly 渠道生成流程所需的全部输入。
 */
data class VasDollyRequest(
    /** 待写入渠道信息的基准 APK。 */
    val baseApkPath: String,
    /** VasDolly 命令行 Jar 路径。 */
    val vasDollyJarPath: String,
    /** 渠道模式：0 单渠道，1 输入多渠道，2 文件多渠道，3 固定列表多选。 */
    val mode: Int,
    /** 单渠道模式使用的渠道名。 */
    val singleChannelName: String,
    /** 输入多渠道模式使用的渠道列表。 */
    val channelArrays: List<String>,
    /** 文件多渠道模式使用的渠道文件路径。 */
    val channelFilePath: String,
    /** 固定列表多选模式使用的渠道列表。 */
    val checkChannels: List<String>,
    /** 是否启用 VasDolly fast mode。 */
    val isFastMode: Boolean,
    /** 是否启用 VasDolly 多线程模式。 */
    val isMultiThreaded: Boolean
)

/**
 * 负责 VasDolly 命令拼装和执行。
 */
class VasDollyService(
    private val commandRunner: CommandRunner
) {

    /**
     * 写入渠道信息。不同模式会拼装不同的 VasDolly put 参数。
     */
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
                // 单渠道直接把渠道写回原 APK 路径。
                command.add("-c")
                command.add(request.singleChannelName)
                command.add(request.baseApkPath)
                command.add(request.baseApkPath)
            }
            1 -> {
                // 多渠道输入模式输出到基准包所在目录。
                command.add(if (request.isMultiThreaded) "-mtc" else "-c")
                command.add(request.channelArrays.joinToString(","))
                if (request.isFastMode) {
                    command.add("-f")
                }
                command.add(request.baseApkPath)
                command.add(File(request.baseApkPath).parent)
            }
            2 -> {
                // 文件模式由 VasDolly 从 channel.txt 一类文件中读取渠道。
                command.add(if (request.isMultiThreaded) "-mtc" else "-c")
                command.add(request.channelFilePath)
                if (request.isFastMode) {
                    command.add("-f")
                }
                command.add(request.baseApkPath)
                command.add(File(request.baseApkPath).parent)
            }
            3 -> {
                // 固定渠道多选和输入多渠道共用逗号拼接参数格式。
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
            val result = commandRunner.run(command, "VasDollyTask") { line ->
                log("VasDolly输出: $line")
            }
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
