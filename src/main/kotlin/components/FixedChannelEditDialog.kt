package components

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import bean.ChannelInputError
import bean.FixedChannelBean
import bean.inputError
import java.util.UUID

@Composable
internal fun FixedChannelEditDialog(
    channels: List<FixedChannelBean>,
    onClose: () -> Unit,
    onSave: (List<FixedChannelBean>, (String?) -> Unit) -> Unit
) {
    // 编辑期间只操作草稿，取消或关闭窗口不会改动已保存的列表。
    val draft = remember { channels.toMutableStateList() }
    val listState = rememberLazyListState()
    var confirmReset by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<ChannelInputError?>(null) }
    var focusId by remember { mutableStateOf<String?>(null) }

    fun save() {
        val invalid = draft.inputError()
        if (invalid != null) {
            error = invalid
            listState.requestScrollToItem(invalid.index)
            return
        }
        saving = true
        onSave(draft.toList()) { message ->
            saving = false
            if (message == null) onClose() else error = ChannelInputError(-1, message)
        }
    }

    Dialog(
        onDismissRequest = { if (!saving) onClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.padding(16.dp).widthIn(max = 584.dp).fillMaxWidth().heightIn(max = 690.dp),
            shape = RoundedCornerShape(18.dp), color = Color.White, elevation = 8.dp
        ) {
            Column(Modifier.padding(horizontal = 22.dp, vertical = 18.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Heading("list", "编辑固定渠道")
                    SmallAction("close", "关闭渠道编辑", iconOnly = true, enabled = !saving, onClick = onClose)
                }
                Text("显示名称用于勾选，渠道 Value 将写入 APK。", Modifier.padding(top = 4.dp, bottom = 14.dp),
                    color = Ink.muted, fontSize = 13.sp)
                Row(
                    Modifier.fillMaxWidth().background(Ink.background, RoundedCornerShape(7.dp))
                        .padding(start = 8.dp, end = 20.dp, top = 7.dp, bottom = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("显示名称", Modifier.weight(1f), Ink.text, fontSize = 13.sp)
                    Text("渠道 Value", Modifier.weight(1.55f), Ink.text, fontSize = 13.sp)
                    Spacer(Modifier.width(32.dp))
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (draft.isEmpty()) {
                        Text("暂无渠道，可添加渠道或恢复默认", Modifier.align(Alignment.Center),
                            color = Ink.muted, fontSize = 14.sp)
                    }
                    LazyColumn(
                        Modifier.fillMaxSize().padding(end = 12.dp), state = listState,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(draft, key = { _, channel -> channel.id }) { index, channel ->
                            val row = index + 1
                            Row(
                                Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val focus = remember { FocusRequester() }
                                if (focusId == channel.id) {
                                    LaunchedEffect(channel.id) {
                                        focus.requestFocus()
                                        focusId = null
                                    }
                                }
                                ChannelCell(channel.name, "第 $row 行显示名称", "显示名称",
                                    Modifier.weight(1f).focusRequester(focus), !saving, error?.index == index) {
                                    draft[index] = draft[index].copy(name = it)
                                    error = null
                                }
                                ChannelCell(channel.value, "第 $row 行渠道 Value", "渠道 Value",
                                    Modifier.weight(1.55f), !saving, error?.index == index) {
                                    draft[index] = draft[index].copy(value = it)
                                    error = null
                                }
                                SmallAction("trash", "删除第 $row 行", iconOnly = true, danger = true, enabled = !saving) {
                                    draft.removeAt(index)
                                    error = null
                                }
                            }
                        }
                    }
                    VerticalScrollbar(rememberScrollbarAdapter(listState), Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                }
                TextButton(onClick = {
                    val id = UUID.randomUUID().toString()
                    draft.add(FixedChannelBean(id, "", ""))
                    focusId = id
                    error = null
                    listState.requestScrollToItem(draft.lastIndex)
                }, enabled = !saving) {
                    Icon(Icons.Default.Add, null, Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("添加渠道")
                }
                error?.let {
                    Text(it.message, Modifier.padding(bottom = 8.dp), color = Ink.danger,
                        fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Divider(color = Ink.divider)
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { confirmReset = true }, enabled = !saving) { Text("恢复默认", color = Ink.muted) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onClose, enabled = !saving) { Text("取消", color = Ink.text) }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = ::save, enabled = !saving, shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.width(88.dp)) { Text(if (saving) "保存中" else "保存") }
                }
            }
        }
        if (confirmReset) {
            AlertDialog(
                onDismissRequest = { confirmReset = false },
                shape = RoundedCornerShape(16.dp),
                title = { Text("恢复默认渠道？") },
                text = { Text("将恢复最初的 10 个渠道并清空勾选。点击「保存」后生效。") },
                dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("返回编辑") } },
                confirmButton = {
                    Button(onClick = {
                        draft.clear()
                        draft.addAll(FixedChannelBean.defaults)
                        error = null
                        listState.requestScrollToItem(0)
                        confirmReset = false
                    }) { Text("确认恢复") }
                }
            )
        }
    }
}

@Composable
private fun ChannelCell(
    value: String, label: String, placeholder: String, modifier: Modifier,
    enabled: Boolean, invalid: Boolean, onChange: (String) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val border = when {
        invalid -> Ink.danger
        focused -> Ink.blue
        else -> Ink.border
    }
    BasicTextField(
        value, onChange,
        modifier.height(36.dp).border(1.dp, border, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp).semantics { contentDescription = label },
        enabled = enabled, singleLine = true, interactionSource = interaction,
        cursorBrush = SolidColor(Ink.blue), textStyle = TextStyle(color = Ink.text, fontSize = 14.sp),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, color = Ink.hint, fontSize = 13.sp)
                inner()
            }
        }
    )
}
