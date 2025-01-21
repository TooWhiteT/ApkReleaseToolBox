package utils

import androidx.compose.ui.awt.ComposeWindow
import javax.swing.JFileChooser
import java.awt.FileDialog

fun ComposeWindow.openDirPicker(selectPathCallback: (String) -> Unit) {
    JFileChooser().apply {
        fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        showOpenDialog(ComposeWindow())
        selectPathCallback(selectedFile?.absolutePath ?: "")
    }
}

fun ComposeWindow.openFilePicker(selectPathCallback: (String) -> Unit) {
    val fileDialog = FileDialog(ComposeWindow())
    fileDialog.isVisible = true
    val directory = fileDialog.directory
    val file = fileDialog.file
    if (directory != null && file != null) {
        selectPathCallback("$directory$file")
    }
}