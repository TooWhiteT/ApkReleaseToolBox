package components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Divider
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image

internal enum class Stage(
    val title: String, val icon: String, val image: String,
    val fileTitle: String, val heading: String, val action: String
) {
    Protect("APK 加固", "shield", "protect", "待加固 APK", "加固配置", "开始加固"),
    Sign("APK 签名", "sign", "sign", "待签名 APK", "签名配置", "开始签名"),
    Channels("渠道生成", "layers", "channels", "基准 APK", "渠道配置", "生成渠道包")
}

@Composable
internal fun TopBar(
    index: Int, onSelect: (Int) -> Unit, auto: Boolean, onAutoChange: (Boolean) -> Unit,
    narrow: Boolean, compact: Boolean, onHelp: () -> Unit
) {
    Column(Modifier.fillMaxWidth().background(Color.White), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(
            Modifier.widthIn(max = 1352.dp).fillMaxWidth()
                .height(if (narrow) 58.dp else if (compact) 68.dp else 76.dp),
            contentAlignment = Alignment.Center
        ) {
            val tight = maxWidth < 1080.dp
            Row(
                Modifier.fillMaxWidth().padding(horizontal = if (tight) 20.dp else 32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(painterResource("toolbox/logo.svg"), null, Modifier.size(if (tight) 34.dp else 38.dp, 42.dp))
                Spacer(Modifier.width(10.dp))
                Text("APK 发布工具箱", color = Ink.title, fontWeight = FontWeight.Bold,
                    fontSize = if (tight) 18.sp else 20.sp)
                Spacer(Modifier.weight(1f))
                Toggle("自动传递", auto, large = true, onCheckedChange = onAutoChange)
                Spacer(Modifier.width(if (tight) 12.dp else 18.dp))
                Separator()
                Spacer(Modifier.width(10.dp))
                SmallAction("help", "使用帮助", iconOnly = true, onClick = onHelp)
            }
            if (!narrow) Navigation(index, tight, onSelect)
        }
        if (narrow) Box(Modifier.height(48.dp)) { Navigation(index, true, onSelect) }
        Divider(color = Ink.border)
    }
}

@Composable
private fun Navigation(index: Int, tight: Boolean, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxHeight().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(if (tight) 16.dp else 38.dp)) {
        Stage.entries.forEach { stage ->
            val selected = index == stage.ordinal
            val color = if (selected) Ink.blue else Color(0xFF586882)
            Box(
                Modifier.fillMaxHeight().width(if (tight) 98.dp else 105.dp)
                    .hand().selectable(selected, role = Role.Tab) { onSelect(stage.ordinal) },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Glyph(stage.icon, color, 20.dp)
                    Text(stage.title, color = color, fontSize = if (tight) 14.sp else 15.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
                }
                if (selected) {
                    Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp)
                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)).background(Ink.blue))
                }
            }
        }
    }
}
