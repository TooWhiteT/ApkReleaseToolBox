package components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun CheckTile(
    title: String, checked: Boolean, modifier: Modifier = Modifier,
    compact: Boolean = false, onChange: (Boolean) -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier.height(if (compact) 34.dp else 38.dp).clip(shape)
            .background(if (checked) Ink.soft else Color.White)
            .border(1.dp, if (checked) Color(0xFFB1CCFF) else Ink.border, shape)
            .hand().toggleable(checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(horizontal = if (compact) 5.dp else 0.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val checkShape = RoundedCornerShape(4.dp)
        Box(
            Modifier.size(15.dp).background(if (checked) Ink.blue else Color.White, checkShape)
                .border(1.dp, if (checked) Ink.blue else Color(0xFFBCCAE0), checkShape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) Icon(Icons.Default.Check, null, Modifier.size(13.dp), Color.White)
        }
        Text(title, color = if (checked) Ink.blue else Ink.text, fontSize = if (compact) 13.sp else 14.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
