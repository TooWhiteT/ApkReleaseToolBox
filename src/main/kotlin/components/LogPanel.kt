package components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.Divider
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bean.LogMessageBean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import utils.formatDate
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

internal class LogState(val list: LazyListState) {
    var autoScroll by mutableStateOf(true)
}

@Composable
internal fun rememberLogState(): LogState {
    val list = rememberLazyListState()
    return remember(list) { LogState(list) }
}

// 加固和签名命令可能携带明文凭证。屏幕、选中文本和剪贴板使用相同的展示文本。
internal fun displayMessage(message: String): String {
    if (message.contains("-akey=") || message.contains("-skey=") ||
        message.contains("--key-pass") || message.contains("--ks-pass")
    ) {
        return "执行命令（已隐藏含凭证的参数）"
    }
    return message
}

internal fun copyText(entries: List<LogMessageBean>): String = entries.joinToString("\n") {
    "${it.timestamp.formatDate()}  ${displayMessage(it.message)}"
}

@Composable
internal fun LogPanel(
    entries: List<LogMessageBean>, onClear: () -> Unit, state: LogState,
    expanded: Boolean, onExpand: () -> Unit, modifier: Modifier
) {
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    var feedback by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(expanded) { if (expanded) focus.requestFocus() }
    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(1700)
            feedback = null
        }
    }
    Panel(modifier.focusRequester(focus).focusable(enabled = expanded)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val compact = maxHeight < 211.dp
            val pad = if (maxWidth < 700.dp) 14.dp else 25.dp
            Column {
                Row(
                    Modifier.fillMaxWidth().height(if (compact) 49.dp else 60.dp).padding(horizontal = pad),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Heading("terminal", "运行日志")
                    Spacer(Modifier.width(9.dp))
                    Text(
                        entries.size.toString(),
                        Modifier.background(Color(0xFFF0F4FA), RoundedCornerShape(6.dp))
                            .widthIn(min = 24.dp).padding(horizontal = 6.dp, vertical = 2.dp),
                        color = Ink.muted, fontSize = 12.sp, textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.weight(1f))
                    Toggle("自动滚动", state.autoScroll) { state.autoScroll = it }
                    Spacer(Modifier.width(14.dp))
                    Separator()
                    Spacer(Modifier.width(10.dp))
                    SmallAction("copy", "复制日志", iconOnly = true) {
                        if (entries.isEmpty()) {
                            feedback = "暂无可复制的日志"
                        } else {
                            val snapshot = entries.toList()
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(copyText(snapshot)), null)
                                    }
                                }
                                feedback = if (result.isSuccess) "已复制日志" else "无法访问剪贴板"
                            }
                        }
                    }
                    SmallAction("trash", "清空日志", iconOnly = true, onClick = onClear)
                    SmallAction(if (expanded) "min" else "max", if (expanded) "收起日志" else "展开日志",
                        iconOnly = true, onClick = onExpand)
                }
                Divider(color = Ink.divider)
                Box(Modifier.fillMaxSize()) {
                    if (entries.isEmpty()) {
                        Text("暂无日志", Modifier.align(Alignment.Center), color = Ink.hint)
                    } else {
                        LaunchedEffect(state.autoScroll, entries) {
                            if (state.autoScroll) {
                                snapshotFlow { entries.size }.conflate().collect {
                                    delay(50)
                                    val last = entries.lastIndex
                                    if (last >= 0) state.list.scrollToItem(last)
                                }
                            }
                        }
                        SelectionContainer {
                            LazyColumn(
                                Modifier.fillMaxSize(), state = state.list,
                                contentPadding = PaddingValues(horizontal = pad, vertical = if (compact) 7.dp else 13.dp)
                            ) {
                                items(entries, key = { it.id }) { LogLine(it) }
                            }
                        }
                        VerticalScrollbar(rememberScrollbarAdapter(state.list), Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                    }
                }
            }
            feedback?.let {
                Text(it, Modifier.align(Alignment.BottomCenter).padding(12.dp)
                    .background(Ink.title, RoundedCornerShape(8.dp)).padding(horizontal = 14.dp, vertical = 7.dp),
                    color = Color.White, fontSize = 13.sp)
            }
        }
    }
}

private enum class Level(val label: String, val color: Color, val background: Color) {
    Info("INFO", Color(0xFF2869E8), Color(0xFFEDF4FF)),
    Success("OK", Ink.green, Color(0xFFE2F8F0)),
    Error("ERROR", Ink.danger, Color(0xFFFFEEF1)),
    Warning("WARN", Color(0xFFAD6414), Color(0xFFFFF2DC))
}

private fun level(text: String) = when {
    "失败" in text || "Error:" in text -> Level.Error
    "已停止" in text || "不能为空" in text || "已中断" in text -> Level.Warning
    "成功" in text || "全部完成" in text -> Level.Success
    else -> Level.Info
}

@Composable
private fun LogLine(entry: LogMessageBean) {
    val text = remember(entry) { displayMessage(entry.message) }
    val level = remember(text) { level(text) }
    val time = remember(entry) { entry.timestamp.formatDate("HH:mm:ss") }
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(time, Modifier.width(73.dp), color = Ink.hint, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 21.sp)
        Text(level.label, Modifier.width(53.dp).background(level.background, RoundedCornerShape(5.dp)),
            color = level.color, fontSize = 11.sp, lineHeight = 20.sp,
            textAlign = TextAlign.Center, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
        Text(text, Modifier.weight(1f), color = if (level == Level.Info) Ink.text else level.color,
            fontSize = 13.sp, lineHeight = 21.sp)
    }
}
