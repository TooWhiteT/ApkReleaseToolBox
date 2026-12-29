package components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val channelMap = mapOf(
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
internal fun FixedChannels(selected: List<String>, onSelectionChanged: (List<String>) -> Unit) {
    val ids = channelMap.keys
    val count = ids.count { it in selected }
    val all = count == ids.size
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("选择渠道")
            Spacer(Modifier.width(8.dp))
            Text("已选 $count / ${ids.size}", color = Ink.blue, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(
                if (all) "取消全选" else "全选",
                Modifier.hand().clickable { onSelectionChanged(if (all) emptyList() else ids.toList()) },
                color = Ink.blue, fontSize = 13.sp
            )
        }
        channelMap.entries.chunked(5).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (id, title) ->
                    CheckTile(title, id in selected, Modifier.weight(1f), compact = true) { checked ->
                        onSelectionChanged(ids.filter { if (it == id) checked else it in selected })
                    }
                }
            }
        }
    }
}
