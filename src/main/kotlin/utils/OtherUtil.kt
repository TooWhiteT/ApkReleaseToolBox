package utils

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

fun copyFileBufferedWithProgress(sourceFile: File, destinationFile: File, progressCallback: (progress: Long, max: Long) -> Unit) {
    val totalBytes = sourceFile.length() // 获取文件总大小
    var copiedBytes: Long = 0
    val bufferSize = 8192 // 缓冲区大小
    val buffer = ByteArray(bufferSize)

    FileInputStream(sourceFile).use { fis ->
        BufferedInputStream(fis).use { bis ->
            FileOutputStream(destinationFile).use { fos ->
                BufferedOutputStream(fos).use { bos ->
                    var bytesRead: Int
                    while (bis.read(buffer).also { bytesRead = it } != -1) {
                        bos.write(buffer, 0, bytesRead)
                        copiedBytes += bytesRead
                        progressCallback(copiedBytes, totalBytes)
//                        val progress = (copiedBytes.toDouble() / totalBytes * 100).toInt()
//                        println("Progress: $progress%")
                    }
                }
            }
        }
    }
}

fun isWindows() = System.getProperty("os.name").lowercase().contains("win")

fun isMac() = System.getProperty("os.name").lowercase().contains("mac")