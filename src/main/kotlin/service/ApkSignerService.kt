package service

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

data class ApkSignRequest(
    val signTargetApkPath: String,
    val signShellPath: String,
    val keyStrokeFilePath: String,
    val strokePassword: String,
    val keyAlias: String,
    val keyPassword: String,
    val isV1Sign: Boolean,
    val isV2Sign: Boolean,
    val isV3Sign: Boolean,
    val isV4Sign: Boolean
)

class ApkSignerService(
    private val commandRunner: CommandRunner
) {

    fun sign(request: ApkSignRequest, log: (String) -> Unit): Boolean {
        val targetApk = copyApk(request.signTargetApkPath, log)
        if (targetApk == null) {
            log("Copy失败 ！！！")
            log("完成！！！！！")
            return false
        }

        log("备份APK over")

        if (!runSignCommand(request, targetApk, log)) {
            log("签名失败 ！！！")
            log("完成！！！！！")
            return false
        }

        log("签名APK over")

        if (!runVerifyCommand(request.signShellPath, targetApk, log)) {
            log("APK验证失败")
            log("完成！！！！！")
            return false
        }

        log("APK验证完成")
        log("完成！！！！！")
        return true
    }

    private fun copyApk(sourceApkPath: String, log: (String) -> Unit): String? {
        return try {
            val sourceFile = File(sourceApkPath)
            val targetFile = File(sourceFile.parent, "app_sign_${System.currentTimeMillis()}.apk")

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
            val command = listOf(
                request.signShellPath,
                "sign",
                "--ks",
                request.keyStrokeFilePath,
                "--ks-key-alias",
                request.keyAlias,
                "--ks-pass",
                "pass:${request.strokePassword}",
                "--key-pass",
                "pass:${request.keyPassword}",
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
            val result = commandRunner.run(command, "SignTask")

            log("签名输出${result.output}")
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
            val command = listOf(
                signShellPath,
                "verify",
                "-v",
                "--print-certs",
                targetApk
            )
            val result = commandRunner.run(command, "SignTask")

            log("验证输出${result.output}")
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
