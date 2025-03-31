import androidx.compose.desktop.ui.tooling.preview.Preview
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import bean.LogMessageBean
import utils.formatDate
import utils.openDirPicker
import utils.openFilePicker

@Composable
@Preview
fun App() {

    val mainViewModel: MainViewModel = ViewModelProvider.create(ViewModelStore(), ViewModelProvider.NewInstanceFactory())[MainViewModel::class]

    println("App -> Composable")

    MaterialTheme {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.Top) {

            PathSettingTable(mainViewModel)

            ControlCenter(mainViewModel)

            mainViewModel.loadConfig()
        }
    }

}

@Composable
fun ControlCenter(mainViewModel: MainViewModel) {

    val msgDialog = remember { mutableStateOf(false) }

    val msgText = remember { mutableStateOf("") }

    val taskState = mainViewModel.taskState.collectAsState()

    println("ControlCenter -> Composable")
    Column(Modifier.fillMaxSize()){
        Button(
            modifier = Modifier.fillMaxWidth(fraction = 0.4f).align(Alignment.CenterHorizontally),
            onClick = {
                if (taskState.value) {
                    mainViewModel.stopTask()
                } else {
                    val check = mainViewModel.checkInfo()
                    if (check.first) {
//                        println("baseApkPath: ${mainViewModel.baseApkPath.value} | buildToolPath: ${mainViewModel.buildToolPath.value} | projectPath: ${mainViewModel.projectPath.value} | keyStrokePath: ${mainViewModel.keyStrokePath.value} | password: ${mainViewModel.keyPassword.value}")
//                    mainViewModel.insertMsg(LogMessageBean(System.currentTimeMillis(), "测试"))
                        mainViewModel.startTask()
                    } else {
                        msgDialog.value = true
                        msgText.value = check.second
                    }
                }
            }
        ) {
            Text(if (taskState.value) "停止" else "开始")
        }
        Button(
            modifier = Modifier.fillMaxWidth(fraction = 0.2f).align(Alignment.CenterHorizontally),
            onClick = {
                mainViewModel.clearMsg()
            }
        ) {
            Text("清除日志", textAlign = TextAlign.Center)
        }
        ConsoleList(mainViewModel.logMsg)
    }

    // 弹出框
    if (msgDialog.value) {
        Dialog(
            onDismissRequest = { msgDialog.value = true }
        ) {
            // 弹出框的内容
            Surface(
                modifier = Modifier.padding(16.dp),
                color = Color(0xFF6200EE), // 紫色背景
                shape = MaterialTheme.shapes.medium,
                elevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "提示",
                        fontSize = 25.sp,
                        style = MaterialTheme.typography.h2,
                        color = Color.White
                    )
                    Text(
                        text = msgText.value,
                        fontSize = 20.sp,
                        style = MaterialTheme.typography.h3,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { msgDialog.value = false },
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = Color(0xFF03DAC5)
                        ) // 按钮颜色
                    ) {
                        Text("确定")
                    }
                }
            }
        }
    }
}

@Composable
fun ConsoleList(list: List<LogMessageBean>) {

    val listState = rememberLazyListState()

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(10.dp).clip(RoundedCornerShape(10.dp)).background(Color.White)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ){
                itemsIndexed(
                    list,
                    key = { _, item -> item.timestamp }
                ) { index, item ->
                    LogRow(title = item.timestamp.formatDate(), text = item.message)
                }
            }
            // 数据变化后自动滚动到底部
            LaunchedEffect(list.size) {
                if (list.isNotEmpty()) {
//                    listState.animateScrollToItem(list.lastIndex)
                    listState.scrollToItem(list.lastIndex)
                }
            }
        }
    }
}

@Composable
fun PathSettingTable(mainViewModel: MainViewModel) {

    println("PathSettingTable -> Composable")
//    println("baseApkPath: ${mainViewModel.baseApkPath.value} | buildToolPath: ${mainViewModel.buildToolPath.value} | projectPath: ${mainViewModel.projectPath.value} | keyStrokePath: ${mainViewModel.keyStrokePath.value}")

    val baseApkPath = mainViewModel.baseApkPath.collectAsState()
    val copyApkPath = mainViewModel.copyApkPath.collectAsState()
    val buildToolPath = mainViewModel.buildToolPath.collectAsState()
    val projectPath = mainViewModel.projectPath.collectAsState()
    val keyStrokePath = mainViewModel.keyStrokePath.collectAsState()
    val keyPassword = mainViewModel.keyPassword.collectAsState()

    Column(Modifier.padding(horizontal = 5.dp, vertical = 5.dp).fillMaxWidth().wrapContentHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        PathRow("基准包路径", baseApkPath.value){
            ComposeWindow().openFilePicker(currentDir = baseApkPath.value) {
                mainViewModel.updateBuildInfoByBaseApkPath(it)
            }
        }
        PathRow("项目路径", projectPath.value) {
            ComposeWindow().openDirPicker(currentDir = projectPath.value) {
                mainViewModel.updateBuildInfoByProjectPath(it)
            }
        }
        PathRow("基准包Copy路径", copyApkPath.value) {
            ComposeWindow().openDirPicker(currentDir = copyApkPath.value) {
                mainViewModel.updateBuildInfoByCopyApkPath(it)
            }
        }
        PathRow("Apksigner脚本路径", buildToolPath.value) {
            ComposeWindow().openFilePicker(currentDir = buildToolPath.value) {
                mainViewModel.updateBuildInfoByBuildToolPath(it)
            }
        }
        PathRow("签名路径", keyStrokePath.value) {
            ComposeWindow().openFilePicker(currentDir = keyStrokePath.value) {
                mainViewModel.updateBuildInfoByKeyStrokePath(it)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Start) {
            TextField(
                value = keyPassword.value,
                onValueChange = {
                    mainViewModel.updateBuildInfoByKeyPassword(it)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.textFieldColors(
                    backgroundColor = Color.Transparent,
                ),
                singleLine = true,
                leadingIcon = {
                    Text("KeyStroke Password:")
                },
//                visualTransformation = PasswordVisualTransformation(),
            )
        }
    }
}

@Composable
fun PathRow(title: String, path: String, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().wrapContentHeight(), horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = click) {
            Text("选择")
        }
        Spacer(modifier = Modifier.width(15.dp))
        Text("$title: ", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(path, modifier = Modifier.weight(1f), textAlign = TextAlign.Justify)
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
