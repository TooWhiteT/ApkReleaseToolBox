import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import components.*
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.context.startKoin
import service.TraySettingsRepository
import java.awt.Dimension

fun main() {
    val settings = startKoin { modules(appModule) }.koin.get<TraySettingsRepository>()
    application {
        val windowIcon = painterResource("images/icon.png")
        val trayIcon = painterResource("toolbox/logo.svg")
        val state = rememberWindowState(
            width = 1000.dp, height = 1000.dp, position = WindowPosition(Alignment.Center)
        )
        val auto by settings.autoTransferEnabled.collectAsState()
        var saveError by remember { mutableStateOf<String?>(null) }
        val setAuto: (Boolean) -> Unit = { enabled ->
            runCatching { settings.saveAutoTransferEnabled(enabled) }
                .onFailure { saveError = "保存自动传递开关失败：${it.message}" }
        }
        Tray(icon = trayIcon, menu = {
            CheckboxItem("是否开启自动传递", auto, onCheckedChange = setAuto)
            Item("Exit Tool", onClick = ::exitApplication)
        })
        Window(
            onCloseRequest = ::exitApplication, state = state,
            title = "加固签名渠道工具箱", icon = windowIcon
        ) {
            LaunchedEffect(window) { window.minimumSize = Dimension(480, 420) }
            val model = koinViewModel<UiViewModel>()
            LaunchedEffect(model) {
                model.loadReinforcementConfig()
                model.loadSignConfig()
                model.loadVasDollyConfig()
            }
            CompositionLocalProvider(LocalPickerOwner provides window) {
                Toolbox(model, auto, setAuto)
            }
            saveError?.let { MessageDialog("自动传递", it, onClose = { saveError = null }) }
        }
    }
}

@Composable
internal fun Toolbox(model: UiViewModel, auto: Boolean, onAutoChange: (Boolean) -> Unit) {
    val index by model.tabIndex.collectAsState()
    val running by model.taskState.collectAsState()
    var expanded by remember { mutableStateOf(false) }
    var help by remember { mutableStateOf(false) }
    val pager = rememberPagerState(initialPage = index, pageCount = { Stage.entries.size })
    LaunchedEffect(index) {
        if (pager.currentPage != index) pager.animateScrollToPage(index)
    }
    LaunchedEffect(pager) {
        // 只在滑动结束后回写页码，避免跨页动画途经签名页时改变目标。
        snapshotFlow { pager.settledPage }.distinctUntilChanged().collect {
            if (index != it) model.updateTabIndex(it)
        }
    }

    ToolboxTheme {
        BoxWithConstraints(
            Modifier.fillMaxSize().background(Ink.background).onPreviewKeyEvent {
                if (expanded && it.key == Key.Escape && it.type == KeyEventType.KeyDown) {
                    expanded = false
                    true
                } else false
            }
        ) {
            val narrow = maxWidth < 820.dp
            val compact = maxHeight < 816.dp && !narrow
            val tight = maxWidth < 1080.dp
            val gap = if (compact || tight) 16.dp else 20.dp
            val side = if (narrow) 16.dp else if (tight) 22.dp else 32.dp
            val vertical = when {
                compact -> 14.dp
                tight -> 20.dp
                else -> 26.dp
            }
            val header = if (narrow) 107.dp else if (compact) 69.dp else 77.dp
            val fileHeight = if (narrow) 246.dp else 0.dp
            val formHeight = if (compact) 445.dp else (maxHeight * .56f).coerceIn(496.dp, 528.dp)
            val pageHeight = if (narrow) formHeight + fileHeight + gap else formHeight
            val logHeight = (maxHeight - header - vertical * 2 - gap - pageHeight)
                .coerceAtLeast(if (compact) 148.dp else 210.dp)
            val scroll = rememberScrollState()
            val logState = rememberLogState()
            val console: @Composable (Modifier) -> Unit = { modifier ->
                LogPanel(model.logMsg, model::clearMsg, logState, expanded, { expanded = !expanded }, modifier)
            }
            if (expanded) {
                console(Modifier.fillMaxSize().padding(20.dp))
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TopBar(index, model::updateTabIndex, auto, onAutoChange, narrow, compact) { help = true }
                    Column(
                        Modifier.widthIn(max = 1352.dp).fillMaxWidth().verticalScroll(scroll)
                            .padding(horizontal = side, vertical = vertical),
                        verticalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        HorizontalPager(pager, Modifier.fillMaxWidth().height(pageHeight)) { page ->
                            val stage = Stage.entries[page]
                            if (narrow) {
                                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                                    ApkPanel(model, stage, auto, running, narrow, compact, Modifier.fillMaxWidth().height(fileHeight))
                                    ConfigurationPanel(model, stage, auto, running, compact, Modifier.fillMaxWidth().height(formHeight))
                                }
                            } else {
                                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                                    val fraction = if (tight) .385f else .405f
                                    ApkPanel(model, stage, auto, running, narrow, compact,
                                        Modifier.weight(fraction).fillMaxHeight())
                                    ConfigurationPanel(model, stage, auto, running, compact,
                                        Modifier.weight(1f - fraction).fillMaxHeight())
                                }
                            }
                        }
                        console(Modifier.fillMaxWidth().height(logHeight))
                    }
                }
                if (scroll.maxValue > 0) {
                    VerticalScrollbar(rememberScrollbarAdapter(scroll), Modifier.align(Alignment.CenterEnd)
                        .padding(top = header).fillMaxHeight())
                }
            }
        }
        if (help) {
            MessageDialog(
                "APK 发布工具箱",
                "单独执行\n选择一个步骤，拖入 APK 或点击选择文件，确认配置后开始任务。\n\n" +
                    "自动传递\n从加固开始，依次完成加固、签名验证和渠道生成。先配置好三个页面，后两步将使用上一步生成的 APK。\n\n" +
                    "运行日志\n支持暂停自动滚动、复制和展开查看。按 Esc 可收起日志。",
                onClose = { help = false }
            )
        }
    }
}
