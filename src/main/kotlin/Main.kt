import androidx.compose.desktop.ui.tooling.preview.Preview
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.Colors
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import bean.LogMessageBean
import utils.openDirPicker
import utils.openFilePicker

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

    val logMsg = remember { mutableStateListOf<LogMessageBean>() }

    Column(Modifier.fillMaxSize()){
        Button(
            modifier = Modifier.fillMaxWidth(fraction = 0.4f).align(Alignment.CenterHorizontally),
            onClick = {
                logMsg.add(LogMessageBean(System.currentTimeMillis(), "测试"))
            }
        ) {
            Text("开始")
        }
        Text("输出台")
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            userScrollEnabled = true,
        ){
            itemsIndexed(logMsg) { index, item ->
                LogRow(title = "${item.timestamp}", text = item.message)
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
    var keyPassword by remember { mutableStateOf("") }

    Column(Modifier.padding(horizontal = 5.dp, vertical = 5.dp).fillMaxWidth().wrapContentHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        PathRow("基准包路径", baseApkPath){
            ComposeWindow().openFilePicker {
                baseApkPath = it
            }
        }
        PathRow("项目路径", projectPath) {
            ComposeWindow().openDirPicker {
                projectPath = it
            }
        }
        PathRow("Build Tool路径", buildToolPath) {
            ComposeWindow().openDirPicker {
                buildToolPath = it
            }
        }
        PathRow("签名路径", keyStrokePath) {
            ComposeWindow().openFilePicker {
                keyStrokePath = it
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Start) {
            TextField(
                value = keyPassword,
                onValueChange = {
                    keyPassword = it
                },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.textFieldColors(
                    backgroundColor = Color.Transparent,
                ),
                singleLine = true,
                leadingIcon = {
                    Text("KeyStroke Password:")
                },
                visualTransformation = PasswordVisualTransformation(),
            )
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

@Composable
fun LogRow(title: String, text: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text)
    }
}

fun main() = application {
    // 应用标识
    val icon = painterResource("images/icon.png")
    // 默认窗口大小
    val windowState = remember { WindowState(width = 1000.dp, height = 1000.dp, position = WindowPosition(Alignment.Center)) }

    Tray(
        icon = icon,
        menu = {
            Item("Exit Tool", onClick = ::exitApplication)
        }
    )

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "签名多渠道一条龙",
        icon = icon
    ) {
        App()
    }
}
