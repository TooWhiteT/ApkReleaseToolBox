package components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun ChannelModeSelector(selectedMode: Int, onModeSelected: (Int) -> Unit) {
    val options = listOf(
        0 to "单渠道",
        1 to "自定义多渠道-输入",
        2 to "自定义多渠道-文件",
        3 to "多渠道-多选"
    )

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        options.forEach { (mode, title) ->
            val selected = selectedMode == mode
            val shape = RoundedCornerShape(8.dp)
            val backgroundColor = if (selected) Color(0xFFEAF3FF) else Color.White
            val borderColor = if (selected) MaterialTheme.colors.primary else Color(0xFFE0E0E0)
            val textColor = if (selected) MaterialTheme.colors.primary else Color(0xFF333333)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(shape)
                    .background(backgroundColor)
                    .border(1.dp, borderColor, shape)
                    .clickable { onModeSelected(mode) }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                RadioIndicator(selected = selected)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    color = textColor,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            }
            if (mode != options.size - 1) {
                Spacer(modifier = Modifier.width(10.dp))
            }
        }
    }
}