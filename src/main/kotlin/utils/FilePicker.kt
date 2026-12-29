package utils

import androidx.compose.ui.awt.ComposeWindow
import javax.swing.JFileChooser
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

fun ComposeWindow.openDirPicker(currentDir: String?, selectPathCallback: (String) -> Unit) {
    JFileChooser().apply {
        currentDir?.also {
            currentDirectory = File(it)
        }
        fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        showOpenDialog(ComposeWindow())
        selectPathCallback(selectedFile?.absolutePath ?: (currentDir ?: ""))
    }
}

fun Frame?.openFilePicker(currentDir: String?, selectPathCallback: (String) -> Unit) {
    val dialog = FileDialog(this, "选择文件", FileDialog.LOAD)
    try {
        currentDir?.takeIf { it.isNotBlank() }?.let {
            val file = File(it)
            dialog.directory = if (file.isDirectory) it else file.parent
        }
        dialog.isVisible = true
        dialog.file?.let { selectPathCallback(File(dialog.directory, it).absolutePath) }
    } finally {
        dialog.dispose()
    }
}
