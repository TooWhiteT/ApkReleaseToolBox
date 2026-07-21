import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragData
import androidx.compose.ui.draganddrop.dragData
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.*
import bean.LogMessageBean
import bean.SelectOption
import components.ChannelModeSelector
import components.FlexMultiSelectWidget
import components.TopBarTab
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.context.startKoin
import service.TraySettingsRepository
import utils.formatDate
import utils.openFilePicker
import java.io.File
import java.net.URI

val channelMap = mapOf(
    "bg_and_guanwang" to "官方",
    "bg_and_360" to "360",
    "bg_and_baidu" to "百度",
    "bg_and_honor" to "荣耀",
    "bg_and_huawei" to "华为",
    "bg_and_oppo" to "OPPO",
    "bg_and_vivo" to "VIVO",
    "bg_and_xiaomi" to "小米",
    "bg_and_yingyongbao" to "应用宝",
    "bg_and_douyin" to "抖音"
)

@Composable
fun App() {

    val uiViewModel: UiViewModel = koinViewModel()

    println("App -> Composable")

    LaunchedEffect(Unit) {
        uiViewModel.loadReinforcementConfig()
        uiViewModel.loadSignConfig()
        uiViewModel.loadVasDollyConfig()
    }

    MaterialTheme {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.Top) {

            TopBar(uiViewModel)

            Content(uiViewModel)

            ControlCenter(uiViewModel)
        }
    }

}

@Composable
fun TopBar(viewModel: UiViewModel) {

    val currentPos = viewModel.tabIndex.collectAsState()
    val tabs = listOf(
        0 to "Apk加固",
        1 to "Apk签名",
        2 to "VasDolly渠道生成"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .background(Color(0xFFF5F7FA))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEach { (index, title) ->
            TopBarTab(
                title = title,
                selected = currentPos.value == index,
                modifier = Modifier.weight(1f),
                onClick = {
                    viewModel.updateTabIndex(index)
                }
            )
        }
    }
}

@Composable
fun Content(viewModel: UiViewModel) {
    val currentPos = viewModel.tabIndex.collectAsState()
    val pagerState = rememberPagerState(
        initialPage = currentPos.value,
        pageCount = { 3 }
    )

    LaunchedEffect(currentPos.value) {
        if (pagerState.currentPage != currentPos.value) {
            pagerState.animateScrollToPage(currentPos.value)
        }
    }

    LaunchedEffect(pagerState) {
        // 只在翻页停稳后同步 Tab，避免 0 -> 2 动画途经第 1 页时把目标页覆盖成 1。
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                if (currentPos.value != page) {
                    viewModel.updateTabIndex(page)
                }
            }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxWidth().wrapContentHeight()
    ) { page ->
        when (page) {
            0 -> ReinforcementContainer(viewModel)
            1 -> SignContainer(viewModel)
            2 -> VasDollyContainer(viewModel)
        }
    }
}

@Composable
fun ReinforcementContainer(viewModel: UiViewModel) {

    val apkProtectShellPath = viewModel.apkProtectShellPath.collectAsState()
    val needApkProtectPath = viewModel.needApkProtectPath.collectAsState()

    val akey = viewModel.baiduAKEY.collectAsState()
    val skey = viewModel.baiduSKEY.collectAsState()

    Column(
        modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp).fillMaxWidth().wrapContentHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DropPathRow(
            title = "加固Apk路径",
            path = needApkProtectPath.value,
            onChooseClick = {
                ComposeWindow().openFilePicker(currentDir = needApkProtectPath.value) {
                    viewModel.updateNeedApkProtectPath(it)
                    viewModel.insertMsg(LogMessageBean(message = "加固Apk路径: $it"))
                }
            },
            onPathSelected = {
                viewModel.updateNeedApkProtectPath(it)
                viewModel.insertMsg(LogMessageBean(message = "加固Apk路径: $it"))
            }
        )
        DropPathRow(
            title = "加固脚本路径",
            path = apkProtectShellPath.value,
            onChooseClick = {
                ComposeWindow().openFilePicker(currentDir = apkProtectShellPath.value) {
                    viewModel.updateApkProtectShellPath(it)
                    viewModel.insertMsg(LogMessageBean(message = "加固脚本路径: $it"))
                }
            },
            onPathSelected = {
                viewModel.updateApkProtectShellPath(it)
                viewModel.insertMsg(LogMessageBean(message = "加固脚本路径: $it"))
            }
        )
        EditRow("Akey配置", akey.value) {
            viewModel.updateAkey(it.trim())
        }
        EditRow("Skey配置", skey.value) {
            viewModel.updateSkey(it.trim())
        }
    }
}

@Composable
fun SignContainer(viewModel: UiViewModel) {

    val v1Sign = viewModel.signV1State.collectAsState()
    val v2Sign = viewModel.signV2State.collectAsState()
    val v3Sign = viewModel.signV3State.collectAsState()
    val v4Sign = viewModel.signV4State.collectAsState()

    val signTargetApkPath = viewModel.signTargetApkPath.collectAsState()
    val keyStrokeFilePath = viewModel.keyStrokeFilePath.collectAsState()
    val strokePassword = viewModel.strokePassword.collectAsState()
    val keyAlias = viewModel.keyAlias.collectAsState()
    val keyPassword = viewModel.keyPassword.collectAsState()
    val signShellPath = viewModel.signShellPath.collectAsState()

    Column(
        Modifier.padding(horizontal = 5.dp, vertical = 5.dp).fillMaxWidth().wrapContentHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DropPathRow(
            title = "签名Apk路径",
            path = signTargetApkPath.value,
            onChooseClick = {
                ComposeWindow().openFilePicker(currentDir = signTargetApkPath.value) {
                    viewModel.upSignTargetApkPath(it)
                    viewModel.insertMsg(LogMessageBean(message = "签名Apk路径: $it"))
                }
            },
            onPathSelected = {
                viewModel.upSignTargetApkPath(it)
                viewModel.insertMsg(LogMessageBean(message = "签名Apk路径: $it"))
            }
        )
        DropPathRow(
            title = "签名脚本路径",
            path = signShellPath.value,
            onChooseClick = {
                ComposeWindow().openFilePicker(currentDir = signShellPath.value) {
                    viewModel.upSignShellPath(it)
                    viewModel.insertMsg(LogMessageBean(message = "签名脚本路径: $it"))
                }
            },
            onPathSelected = {
                viewModel.upSignShellPath(it)
                viewModel.insertMsg(LogMessageBean(message = "签名脚本路径: $it"))
            }
        )
        DropPathRow(
            title = "KeyStrokeFile路径",
            path = keyStrokeFilePath.value,
            onChooseClick = {
                ComposeWindow().openFilePicker(currentDir = keyStrokeFilePath.value) {
                    viewModel.upKeyStrokeFilePath(it)
                    viewModel.insertMsg(LogMessageBean(message = "KeyStrokeFile路径: $it"))
                }
            },
            onPathSelected = {
                viewModel.upKeyStrokeFilePath(it)
                viewModel.insertMsg(LogMessageBean(message = "KeyStrokeFile路径: $it"))
            }
        )
        EditRow("StrokePassword", strokePassword.value, secureText = true) {
            viewModel.upStrokePassword(it)
        }
        EditRow("KeyAlias", keyAlias.value) {
            viewModel.upKeyAlias(it)
        }
        EditRow("KeyPassword", keyPassword.value, secureText = true) {
            viewModel.upKeyPassword(it)
        }
        Spacer(Modifier.height(5.dp))
        Text("签名版本:")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Row(verticalAlignment = Alignment.CenterVertically){
                Text("V1:")
                Checkbox(
                    checked = v1Sign.value,
                    onCheckedChange = {
                        println("V1Sign: $it")
                        viewModel.upSignV1State(it)
                    }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically){
                Text("V2:")
                Checkbox(
                    checked = v2Sign.value,
                    onCheckedChange = {
                        println("V2Sign: $it")
                        viewModel.upSignV2State(it)
                    }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically){
                Text("V3:")
                Checkbox(
                    checked = v3Sign.value,
                    onCheckedChange = {
                        println("V3Sign: $it")
                        viewModel.upSignV3State(it)
                    }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("V4:")
                Checkbox(
                    checked = v4Sign.value,
                    onCheckedChange = {
                        println("V4Sign: $it")
                        viewModel.upSignV4State(it)
                    }
                )
            }
        }
    }
}

@Composable
fun VasDollyContainer(viewModel: UiViewModel) {

    val fastMode = viewModel.isFastMode.collectAsState()
    val multiThread = viewModel.isMultiThreaded.collectAsState()

    val baseApkPath = viewModel.baseApkPath.collectAsState()
    val vasDollyJarPath = viewModel.vasDollyJarPath.collectAsState()
    val mode = viewModel.mode.collectAsState()

    val singleChannelName = viewModel.singleChannelName.collectAsState()
    val channelArrays = viewModel.channelArrays.collectAsState()
    val channelFilePath = viewModel.channelFilePath.collectAsState()
    val checkChannels = viewModel.checkChannels.collectAsState()

    Column(
        Modifier.padding(horizontal = 5.dp, vertical = 5.dp).fillMaxWidth().wrapContentHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DropPathRow(
            title = "基准包路径",
            path = baseApkPath.value,
            onChooseClick = {
                ComposeWindow().openFilePicker(currentDir = baseApkPath.value) {
                    viewModel.upBaseApkPath(it)
                    viewModel.insertMsg(LogMessageBean(message = "基准包路径: $it"))
                }
            },
            onPathSelected = {
                viewModel.upBaseApkPath(it)
                viewModel.insertMsg(LogMessageBean(message = "基准包路径: $it"))
            }
        )
        DropPathRow(
            title = "VallDollyJar包路径",
            path = vasDollyJarPath.value,
            onChooseClick = {
                ComposeWindow().openFilePicker(currentDir = vasDollyJarPath.value) {
                    viewModel.upVasDollyJarPath(it)
                    viewModel.insertMsg(LogMessageBean(message = "VallDollyJar包路径: $it"))
                }
            },
            onPathSelected = {
                viewModel.upVasDollyJarPath(it)
                viewModel.insertMsg(LogMessageBean(message = "VallDollyJar包路径: $it"))
            }
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Button(onClick = { viewModel.getApkChannelInfo() }) {
                Text("获取APK渠道信息")
            }
            Button(onClick = { viewModel.removeApkChannel() }) {
                Text("删除APK渠道")
            }
            Button(onClick = { viewModel.getApkVerifyInfo() }) {
                Text("获取APK签名方式")
            }
        }

        ChannelModeSelector(
            selectedMode = mode.value,
            onModeSelected = viewModel::upMode
        )

        when (mode.value) {
            1 -> {
                EditRow("自定义渠道(多个渠道用,分隔)", channelArrays.value.joinToString(",")) {
                    viewModel.upChannels(it.split(",").toMutableList())
                }
            }
            2 -> {
                DropPathRow(
                    title = "自定义渠道文件路径",
                    path = channelFilePath.value,
                    onChooseClick = {
                        ComposeWindow().openFilePicker(currentDir = channelFilePath.value) {
                            viewModel.upChannelFilePath(it)
                            viewModel.insertMsg(LogMessageBean(message = "自定义渠道文件路径: $it"))
                        }
                    },
                    onPathSelected = {
                        viewModel.upChannelFilePath(it)
                        viewModel.insertMsg(LogMessageBean(message = "自定义渠道文件路径: $it"))
                    }
                )
            }
            3 -> {
                val map = channelMap.map { SelectOption(id = it.key, text = it.value) }
                checkChannels.value.forEach { opt ->
                    map.find { it.id == opt}?.isSelected = true
                }
                MultipleChannelFlex("固定渠道-多选", map, updateCallback = {
                    viewModel.upCheckChannels(it)
                })
            }
            else -> {
                EditRow("渠道名", singleChannelName.value) {
                    viewModel.upSingleChannel(it)
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically){
            Text("FastMode:")
            Checkbox(
                checked = fastMode.value,
                onCheckedChange = {
                    println("FastMode: $it")
                    viewModel.upFastMode(it)
                }
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically){
            Text("多线程支持:")
            Checkbox(
                checked = multiThread.value,
                onCheckedChange = {
                    println("MultiThreaded: $it")
                    viewModel.upMultiThreaded(it)
                }
            )
        }
    }
}

@Composable
fun VasDollyForm(viewModel: UiViewModel) {
    val mode = viewModel.mode.collectAsState()
    val singleChannelName = viewModel.singleChannelName.collectAsState()
    val channelArrays = viewModel.channelArrays.collectAsState()
    val channelFilePath = viewModel.channelFilePath.collectAsState()

    when (mode.value) {
        1 -> {
            EditRow("自定义渠道(多个渠道用,分隔)", channelArrays.value.joinToString(",")) {
                viewModel.upChannels(it.split(",").toMutableList())
            }
        }
        2 -> {
            PathRow("自定义渠道文件", channelFilePath.value) {
                ComposeWindow().openFilePicker(currentDir = channelFilePath.value) {
                    viewModel.upChannelFilePath(it)
                }
            }
        }
        else -> {
            EditRow("渠道名", singleChannelName.value) {
                viewModel.upSingleChannel(it)
            }
        }
    }
}

@Composable
fun ControlCenter(viewModel: UiViewModel) {

    val msgDialog = remember { mutableStateOf(false) }

    val msgText = remember { mutableStateOf("") }

    val taskState = viewModel.taskState.collectAsState()

    println("ControlCenter -> Composable")
    Column(Modifier.fillMaxSize()){
        Button(
            modifier = Modifier.fillMaxWidth(fraction = 0.4f).align(Alignment.CenterHorizontally),
            onClick = {
                if (taskState.value) {
                    viewModel.stopTask()
                } else {
                    val check = viewModel.checkInfo()
                    if (check.first) {
                        viewModel.startTask()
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
                viewModel.clearMsg()
            }
        ) {
            Text("清除日志", textAlign = TextAlign.Center)
        }
        ConsoleList(viewModel.logMsg)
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
                    key = { _, item -> item.id }
                ) { _, item ->
                    LogRow(title = item.timestamp.formatDate(), text = item.message)
                }
            }
            // 合并短时间内的高频变化，避免每条日志都启动一次滚动。
            LaunchedEffect(list.size) {
                delay(50)
                val lastIndex = list.lastIndex
                if (lastIndex >= 0) {
                    listState.scrollToItem(lastIndex)
                }
            }
        }
    }
}

@Composable
fun MultipleChannelFlex(title: String, channerls: List<SelectOption>, updateCallback: (List<String>) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(color = Color.White)
            .padding(10.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Top
    ) {
        Text(title)
        Spacer(Modifier.height(10.dp))
        FlexMultiSelectWidget(
            options = channerls,
            onSelectionChanged = { selects ->
                val content = selects.filter { it.isSelected }.map { it.id }
//                println("select value: $content")
                updateCallback(content)
            }
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DropPathRow(
    title: String,
    path: String,
    allowedExtensions: Set<String> = emptySet(),
    onChooseClick: () -> Unit,
    onPathSelected: (String) -> Unit
) {
    var dragging by remember { mutableStateOf(false) }

    val target = remember(allowedExtensions, onPathSelected) {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) {
                dragging = true
            }

            override fun onExited(event: DragAndDropEvent) {
                dragging = false
            }

            override fun onEnded(event: DragAndDropEvent) {
                dragging = false
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                dragging = false
                val droppedPath = event.firstDroppedFilePath() ?: return false
                if (!droppedPath.hasAllowedExtension(allowedExtensions)) {
                    return false
                }
                onPathSelected(droppedPath)
                return true
            }
        }
    }

    val shape = RoundedCornerShape(8.dp)
    val borderColor = if (dragging) MaterialTheme.colors.primary else Color(0xFFDDE3EA)
    val backgroundColor = if (dragging) Color(0xFFEAF3FF) else Color(0xFFFAFBFC)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor, shape)
            .dragAndDropTarget(
                shouldStartDragAndDrop = { event ->
                    event.dragData() is DragData.FilesList
                },
                target = target
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(onClick = onChooseClick) {
            Text("选择")
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF333333))
            Spacer(Modifier.height(3.dp))
            Text(
                text = path.ifEmpty { "拖拽文件到此区域或点击选择" },
                color = if (path.isEmpty()) Color(0xFF8A8A8A) else Color(0xFF4A4A4A),
                fontSize = 13.sp
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
private fun DragAndDropEvent.firstDroppedFilePath(): String? {
    val files = (dragData() as? DragData.FilesList)?.readFiles()
    return files?.firstOrNull()?.toFilePath()
}

private fun String.toFilePath(): String {
    return runCatching { File(URI(this)).absolutePath }.getOrElse { this }
}

private fun String.hasAllowedExtension(allowedExtensions: Set<String>): Boolean {
    if (allowedExtensions.isEmpty()) {
        return true
    }
    val normalizedPath = lowercase()
    return allowedExtensions.any { ext ->
        normalizedPath.endsWith(ext.lowercase().removePrefix(".").let { ".$it" })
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
fun EditRow(
    title: String,
    value: String,
    secureText: Boolean = false,
    onValueChange: (String) -> Unit
) {
    var textVisible by remember(title) { mutableStateOf(!secureText) }

    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
            },
            modifier = Modifier.fillMaxWidth(),
            colors = TextFieldDefaults.outlinedTextFieldColors(
                backgroundColor = Color.White,
                focusedBorderColor = MaterialTheme.colors.primary,
                unfocusedBorderColor = Color(0xFFE0E0E0),
                focusedLabelColor = MaterialTheme.colors.primary,
                unfocusedLabelColor = Color(0xFF666666),
                cursorColor = MaterialTheme.colors.primary
            ),
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            label = {
                Text(title, fontSize = 13.sp)
            },
            visualTransformation = if (secureText && !textVisible) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            trailingIcon = if (secureText) {
                {
                    IconButton(onClick = { textVisible = !textVisible }) {
                        Icon(
                            imageVector = if (textVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (textVisible) "隐藏内容" else "显示内容",
                            tint = Color(0xFF666666)
                        )
                    }
                }
            } else {
                null
            }
        )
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

fun main() {
    val koinApplication = startKoin {
        modules(appModule)
    }
    val traySettingsRepository = koinApplication.koin.get<TraySettingsRepository>()

    application {
        // 应用标识
        val icon = painterResource("images/icon.png")
        // 默认窗口大小
        val windowState = remember { WindowState(width = 1000.dp, height = 1000.dp, position = WindowPosition(Alignment.Center)) }

        val isAutoTransferEnabled = traySettingsRepository.autoTransferEnabled.collectAsState()

        Tray(
            icon = icon,
            menu = {
                CheckboxItem("是否开启自动传递", isAutoTransferEnabled.value) { enabled ->
                    runCatching {
                        traySettingsRepository.saveAutoTransferEnabled(enabled)
                    }.onFailure { error ->
                        System.err.println("保存自动传递开关失败: ${error.message}")
                    }
                }
                Item("Exit Tool", onClick = ::exitApplication)
            }
        )

        Window(
            onCloseRequest = ::exitApplication,
            state = windowState,
            title = "加固签名渠道工具箱",
            icon = icon
        ) {
            App()
        }
    }
}
