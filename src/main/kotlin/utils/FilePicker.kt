package utils

import androidx.compose.ui.awt.ComposeWindow
import javax.swing.JFileChooser
import java.awt.FileDialog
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

fun ComposeWindow.openFilePicker(currentDir: String?, selectPathCallback: (String) -> Unit) {
    val fileDialog = FileDialog(ComposeWindow())
    currentDir?.also { dir ->
        fileDialog.directory = dir
    }
    fileDialog.isVisible = true
    val directory = fileDialog.directory
    val file = fileDialog.file
    if (directory != null && file != null) {
        selectPathCallback("$directory$file")
    }
}