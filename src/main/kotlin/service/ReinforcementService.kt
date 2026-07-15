package service

import java.io.File
import java.io.IOException

/** APK 加固流程所需的全部输入。 */
data class ReinforcementRequest(
    /** 百度加固 akey */
    val akey: String,
    /** 百度加固 skey */
    val skey: String,
    /** 加固命令或脚本路径。 */
    val apkProtectShellPath: String,
    /** 待加固 APK 路径。 */
    val needApkProtectPath: String,
    /** 禁用缓存，默认开启  */
    val hasCache: Boolean = true,
    /** 打印详细日志 */
    val inputDetailedLoo: Boolean = false
)

/**
 * 负责 APK 加固命令的拼装和执行。
 *
 * 当前只完成业务入口、请求模型、日志和命令执行框架；具体命令参数由实际加固工具决定。
 */
class ReinforcementService(
    private val commandRunner: CommandRunner
) {

    fun reinforce(request: ReinforcementRequest, log: (String) -> Unit): Boolean {
        val command = buildReinforcementCommand(request)

        return try {
            val result = commandRunner.run(command, "ReinforcementTask") { line ->
                log("加固输出: $line")
            }
            if (result.isSuccess) {
                log("APK 加固成功！")
                true
            } else {
                log("APK 加固失败！错误代码：${result.exitCode}")
                false
            }
        } catch (e: IOException) {
            e.printStackTrace()
            log("Reinforcement Error: ${e.message}")
            false
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            log("Reinforcement Error: ${e.message}")
            false
        }
    }

    /** 输出文件放在输入 APK 同目录，并在原文件名后增加 `_jiagu`。 */
    private fun buildReinforcementCommand(request: ReinforcementRequest): List<String> {
        val inputApk = File(request.needApkProtectPath).absoluteFile
        val outputDirectory = inputApk.parentFile ?: File(".").absoluteFile
        val outputFileName = if (inputApk.extension.isEmpty()) {
            "${inputApk.name}$OUTPUT_FILE_SUFFIX"
        } else {
            "${inputApk.nameWithoutExtension}$OUTPUT_FILE_SUFFIX.${inputApk.extension}"
        }
        val outputApk = File(outputDirectory, outputFileName)

        val cmd = mutableListOf(
            request.apkProtectShellPath,
            "$AKEY_ARGUMENT_PREFIX${request.akey}",
            "$SKEY_ARGUMENT_PREFIX${request.skey}",
            "-i=${inputApk.absolutePath}",
            "-o=${outputApk.absolutePath}"
        )

        if (request.hasCache) {
            cmd += "-nocache"
        }
        if (request.inputDetailedLoo) {
            cmd += "-v"
        }
        return cmd
    }

    private companion object {
        const val AKEY_ARGUMENT_PREFIX = "-akey="
        const val SKEY_ARGUMENT_PREFIX = "-skey="
        const val OUTPUT_FILE_SUFFIX = "_jiagu"
    }
}
