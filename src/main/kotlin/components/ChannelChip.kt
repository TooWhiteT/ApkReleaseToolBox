package components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bean.SelectOption

// 单个选项组件
@Composable
fun SelectableChip(
    option: SelectOption,
    onSelectionChanged: (SelectOption) -> Unit,
    modifier: Modifier = Modifier
) {

    val isSelected = remember { mutableStateOf(option.isSelected) }

    val backgroundColor = if (isSelected.value) {
        Color(0xFF1989FA)
    } else {
        Color.Transparent
    }

    val textColor = if (isSelected.value) {
        Color.White
    } else {
        Color.Black
    }

    val borderColor = if (isSelected.value) {
        Color.Transparent
    } else {
        Color(0xFF1989FA)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(backgroundColor)
            .border(
                width = 2.dp,
                color = borderColor,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable {
                isSelected.value = !isSelected.value
                onSelectionChanged(option.copy(isSelected = isSelected.value))
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row (verticalAlignment = Alignment.CenterVertically) {
            if (isSelected.value) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Localized description",
                    modifier = Modifier.size(16.dp),
                    tint = Color.White
                )
                Spacer(Modifier.width(8.dp))
            } else {
                null
            }
            Text(
                text = option.text,
                color = textColor,
                fontSize = 14.sp,
                fontWeight = if (isSelected.value) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}