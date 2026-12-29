package components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val modes = listOf("单渠道", "批量输入", "文件导入", "固定渠道")

@Composable
internal fun ChannelModeSelector(selectedMode: Int, onModeSelected: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Label("生成方式")
        Row(
            Modifier.fillMaxWidth().background(Color(0xFFF0F4FA), RoundedCornerShape(9.dp))
                .padding(4.dp).selectableGroup()
        ) {
            modes.forEachIndexed { mode, title ->
                val selected = mode == selectedMode
                val shape = RoundedCornerShape(6.dp)
                Box(
                    Modifier.weight(1f).height(31.dp)
                        .then(if (selected) Modifier.shadow(2.dp, shape).background(Color.White) else Modifier.clip(shape))
                        .hand().selectable(selected, role = Role.RadioButton) { onModeSelected(mode) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(title, color = if (selected) Ink.blue else Ink.text, fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
    }
}
