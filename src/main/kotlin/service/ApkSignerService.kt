package service

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

/**
 * APK 签名流程所需的全部输入。
 */
data class ApkSignRequest(
    /** 待签名 APK 路径。 */
    val signTargetApkPath: String,
    /** apksigner 可执行脚本路径。 */
    val signShellPath: String,
    /** keystore 文件路径。 */
    val keyStrokeFilePath: String,
    /** keystore 密码。 */
    val strokePassword: String,
    /** keystore 中的 key alias。 */
    val keyAlias: String,
    /** key 密码。 */
    val keyPassword: String,
    /** 是否启用 APK Signature Scheme v1。 */
    val isV1Sign: Boolean,
    /** 是否启用 APK Signature Scheme v2。 */
    val isV2Sign: Boolean,
    /** 是否启用 APK Signature Scheme v3。 */
    val isV3Sign: Boolean,
    /** 是否启用 APK Signature Scheme v4。 */
    val isV4Sign: Boolean
)

/** 签名及验证结果；成功时 [outputApkPath] 是可用于生成渠道包的已签名 APK。 */
data class ApkSignResult(
    val success: Boolean,
    val outputApkPath: String? = null
)

/**
 * 负责 APK 签名业务流程：复制原包、执行 apksigner sign、执行 apksigner verify。
 */
class ApkSignerService(
    private val commandRunner: CommandRunner
) {

    /**
     * 执行完整签名流程。
     *
     * 只有签名和验证都成功时才返回产物路径；详细原因通过 log 回调写入 UI 日志。
     */
    fun sign(request: ApkSignRequest, log: (String) -> Unit): ApkSignResult {
        val targetApk = copyApk(request.signTargetApkPath, log)
        if (targetApk == null) {
            log("Copy失败 ！！！")
            log("完成！！！！！")
            return ApkSignResult(success = false)
        }

        log("备份APK over")

        if (!runSignCommand(request, targetApk, log)) {
            log("签名失败 ！！！")
            log("完成！！！！！")
            return ApkSignResult(success = false)
        }

        log("签名APK over")

        if (!runVerifyCommand(request.signShellPath, targetApk, log)) {
            log("APK验证失败")
            log("完成！！！！！")
            return ApkSignResult(success = false)
        }

        if (!File(targetApk).isFile) {
            log("签名失败：验证完成，但未找到签名 APK $targetApk")
            log("完成！！！！！")
            return ApkSignResult(success = false)
        }

        log("APK验证完成")
        log("完成！！！！！")
        return ApkSignResult(success = true, outputApkPath = targetApk)
    }

    private fun copyApk(sourceApkPath: String, log: (String) -> Unit): String? {
        return try {
            // 不直接修改原 APK，先在同目录生成一份带时间戳的签名目标文件。
            val sourceFile = File(sourceApkPath)
            val targetFileName = buildString {
                append(sourceFile.nameWithoutExtension)
                append("_${(0..100).random()}${('A'..'Z').random()}_sign")
                if (sourceFile.extension.isNotEmpty()) {
                    append('.')
                    append(sourceFile.extension)
                }
            }
            val targetFile = File(sourceFile.parent, targetFileName)

            val totalBytes = sourceFile.length()
            val buffer = ByteArray(8192)

            FileInputStream(sourceFile).use { fis ->
                BufferedInputStream(fis).use { bis ->
                    FileOutputStream(targetFile).use { fos ->
                        BufferedOutputStream(fos).use { bos ->
                            var bytesRead: Int
                            while (bis.read(buffer).also { bytesRead = it } != -1) {
                                bos.write(buffer, 0, bytesRead)
                            }
                        }
                    }
                }
            }

            log("copy 文件大小:$totalBytes")
            targetFile.absolutePath
        } catch (e: IOException) {
            e.printStackTrace()
            log("copy Error: ${e.message}")
            null
        }
    }

    private fun runSignCommand(request: ApkSignRequest, targetApk: String, log: (String) -> Unit): Boolean {
        return try {
            // apksigner 通过显式参数控制 v1-v4 签名开关，保持和页面复选框一致。
            val command = listOf(
                request.signShellPath,
                "sign",
                "--ks",
                request.keyStrokeFilePath,
                "--ks-key-alias",
                request.keyAlias,
                "--ks-pass",
                "stdin",
                "--key-pass",
                "stdin",
                "--v1-signing-enabled",
                if (request.isV1Sign) "true" else "false",
                "--v2-signing-enabled",
                if (request.isV2Sign) "true" else "false",
                "--v3-signing-enabled",
                if (request.isV3Sign) "true" else "false",
                "--v4-signing-enabled",
                if (request.isV4Sign) "true" else "false",
                targetApk
            )
            // apksigner 按密钥库密码、私钥密码的顺序读取两行，避免密码进入命令行和日志。
            val result = commandRunner.run(command, "SignTask", listOf(request.strokePassword, request.keyPassword)) { line ->
                log("签名输出: $line")
            }
            if (result.isSuccess) {
                log("APK 签名成功！")
                true
            } else {
                log("APK 签名失败！错误代码：${result.exitCode}")
                false
            }
        } catch (e: IOException) {
            e.printStackTrace()
            log("sign Error: ${e.message}")
            false
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            log("sign Error: ${e.message}")
            false
        }
    }

    private fun runVerifyCommand(signShellPath: String, targetApk: String, log: (String) -> Unit): Boolean {
        return try {
            // 签名完成后立即 verify，输出证书信息，便于用户确认签名结果。
            val command = listOf(
                signShellPath,
                "verify",
                "-v",
                "--print-certs",
                targetApk
            )
            val result = commandRunner.run(command, "SignTask") { line ->
                log("验证输出: $line")
            }
            if (result.isSuccess) {
                log("APK 验证成功！")
                true
            } else {
                log("APK 验证失败！错误代码：${result.exitCode}")
                false
            }
        } catch (e: IOException) {
            e.printStackTrace()
            log("sign verify Error: ${e.message}")
            false
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            log("sign verify Error: ${e.message}")
            false
        }
    }
}
