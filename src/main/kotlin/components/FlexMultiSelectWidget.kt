package components

import UiViewModel
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun FixedChannels(model: UiViewModel, compact: Boolean) {
    val channels by model.fixedChannels.collectAsState()
    var editing by remember { mutableStateOf(false) }
    val count = channels.count { it.isSelected }
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Label("选择渠道")
            Spacer(Modifier.width(8.dp))
            Text("已选 $count / ${channels.size}", color = Ink.blue, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.hand().clickable(role = Role.Button) { editing = true }.fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Outlined.Edit, null, Modifier.size(15.dp), Ink.blue)
                Text("编辑渠道", color = Ink.blue, fontSize = 13.sp)
            }
            if (channels.isNotEmpty()) {
                Spacer(Modifier.width(12.dp))
                Separator()
                Spacer(Modifier.width(12.dp))
                Text(
                    if (count == channels.size) "取消全选" else "全选",
                    Modifier.hand().clickable(role = Role.Button) { model.toggleAllFixedChannels() },
                    color = Ink.blue, fontSize = 13.sp
                )
            }
        }
        if (channels.isEmpty()) {
            Text("暂无固定渠道，点击「编辑渠道」添加", color = Ink.muted, fontSize = 13.sp)
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val minWidth = if (channels.any { it.name.length > 4 }) 126.dp else 82.dp
                val columns = ((maxWidth + 8.dp) / (minWidth + 8.dp)).toInt().coerceIn(1, 5)
                val rows = (channels.size + columns - 1) / columns
                val visibleRows = minOf(rows, if (compact) 2 else 3)
                val state = rememberLazyGridState()
                val scrollable = rows > visibleRows
                Box(Modifier.height((visibleRows * 41 - 7).dp)) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns), state = state,
                        modifier = Modifier.fillMaxSize().padding(end = if (scrollable) 12.dp else 0.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        items(channels, key = { it.id }) { channel ->
                            Hint("${channel.name} · ${channel.value}") {
                                CheckTile(channel.name, channel.isSelected, Modifier.fillMaxWidth(), compact = true) {
                                    model.toggleFixedChannel(channel.id)
                                }
                            }
                        }
                    }
                    if (scrollable) {
                        VerticalScrollbar(rememberScrollbarAdapter(state), Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                    }
                }
            }
        }
    }
    if (editing) {
        FixedChannelEditDialog(channels, onClose = { editing = false }, onSave = model::saveFixedChannels)
    }
}
