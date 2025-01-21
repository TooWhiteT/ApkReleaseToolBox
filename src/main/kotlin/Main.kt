import androidx.compose.desktop.ui.tooling.preview.Preview
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.Button
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import java.awt.SystemColor.text
import javax.swing.JFileChooser

@Composable
@Preview
fun App() {

    MaterialTheme {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.Top) {
            PathSettingTable()
            ControlCenter()
        }
    }

}

@Composable
fun ControlCenter() {
    Column(Modifier.fillMaxSize()){
        Button(
            modifier = Modifier.fillMaxWidth(fraction = 0.4f).align(Alignment.CenterHorizontally),
            onClick = {  }
        ) {
            Text("开始")
        }
        Text("输出台")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            elevation = 10.dp
        ){
            LazyColumn(Modifier.fillMaxSize()){

            }
        }
    }
}

@Composable
fun PathSettingTable() {

    var baseApkPath by remember { mutableStateOf("") }
    var buildToolPath by remember { mutableStateOf("") }
    var projectPath by remember { mutableStateOf("") }
    var keyStrokePath by remember { mutableStateOf("") }

    Column(Modifier.padding(horizontal = 5.dp, vertical = 5.dp).fillMaxWidth().wrapContentHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        PathRow("基准包路径", baseApkPath){
            JFileChooser().apply {
                fileSelectionMode = JFileChooser.FILES_ONLY
                showOpenDialog(ComposeWindow())
                baseApkPath = selectedFile?.absolutePath ?: ""
            }
        }
        PathRow("项目路径", projectPath) {
            JFileChooser().apply {
                fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                showOpenDialog(ComposeWindow())
                projectPath = selectedFile?.absolutePath ?: ""
            }
        }
        PathRow("BuildTool路径", buildToolPath) {
            JFileChooser().apply {
                fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                showOpenDialog(ComposeWindow())
                buildToolPath = selectedFile?.absolutePath ?: ""
            }
        }
        PathRow("签名路径", keyStrokePath) {
            JFileChooser().apply {
                fileSelectionMode = JFileChooser.FILES_ONLY
                showOpenDialog(ComposeWindow())
                keyStrokePath = selectedFile?.absolutePath ?: ""
            }
        }
    }
}

@Composable
fun PathRow(title: String, path: String, click: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = click) {
            Text("选择")
        }
        Spacer(modifier = Modifier.width(15.dp))
        Text("$title:")
        Text(path)
    }
}


fun main() = application {
    val icon = painterResource("images/icon.png")
    Tray(
        icon = icon,
        menu = {
            Item("Exit Tool", onClick = ::exitApplication)
        }
    )
    Window(
        onCloseRequest = ::exitApplication,
        title = "签名多渠道一条龙",
        icon = icon
    ) {
        App()
    }
}
