package components

import UiViewModel
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bean.LogMessageBean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
internal fun ApkPanel(
    model: UiViewModel, stage: Stage, auto: Boolean, running: Boolean,
    narrow: Boolean, compact: Boolean, modifier: Modifier
) {
    val path by when (stage) {
        Stage.Protect -> model.needApkProtectPath
        Stage.Sign -> model.signTargetApkPath
        Stage.Channels -> model.baseApkPath
    }.collectAsState()
    val mode by model.mode.collectAsState()
    val channels = stage == Stage.Channels
    val linked = auto && stage != Stage.Protect
    val select: (String) -> Unit = { file ->
        when (stage) {
            Stage.Protect -> model.updateNeedApkProtectPath(file)
            Stage.Sign -> model.upSignTargetApkPath(file)
            Stage.Channels -> model.upBaseApkPath(file)
        }
        val action = if (file.isBlank()) "已移除${stage.fileTitle}" else "${stage.fileTitle}路径: $file"
        model.insertMsg(LogMessageBean(message = action))
    }
    Panel(modifier) {
        Column(Modifier.fillMaxSize().padding(
            horizontal = if (narrow) 16.dp else if (compact) 18.dp else 24.dp,
            vertical = if (narrow) 12.dp else if (compact) 18.dp else 24.dp
        )) {
            Row(Modifier.fillMaxWidth().height(30.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Heading("box", stage.fileTitle)
                if (!linked && path.isNotEmpty()) {
                    SmallAction("close", "移除", enabled = !running, danger = true) { select("") }
                }
            }
            Spacer(Modifier.height(if (narrow) 6.dp else if (compact) 12.dp else 18.dp))
            DropArea(stage, path, linked, !running && !linked, select, narrow, Modifier.weight(1f).fillMaxWidth())
            Spacer(Modifier.height(if (narrow) 7.dp else if (compact) 12.dp else 16.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Glyph("folder", Ink.hint, 17.dp)
                val hint = when (stage) {
                    Stage.Protect -> "加固包将保存在原文件所在目录"
                    Stage.Sign -> "签名包将保存在原文件所在目录"
                    Stage.Channels -> if (mode == 0) "单渠道会写入基准 APK" else "渠道包将保存在基准包所在目录"
                }
                Text(hint, color = Ink.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (channels) {
                Spacer(Modifier.height(if (narrow || compact) 5.dp else 12.dp))
                ChannelTools(model, enabled = !running && (!linked || path.isNotBlank()))
            }
        }
    }
}

@Composable
private fun ChannelTools(model: UiViewModel, enabled: Boolean) {
    var confirm by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val iconsOnly = maxWidth < 250.dp
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
            SmallAction("search", "查看渠道", iconsOnly, enabled, onClick = model::getApkChannelInfo)
            Separator()
            SmallAction("shield", "签名方式", iconsOnly, enabled, onClick = model::getApkVerifyInfo)
            Separator()
            SmallAction("trash", "删除渠道", iconsOnly, enabled, danger = true) { confirm = true }
        }
    }
    if (confirm) {
        MessageDialog(
            "删除渠道信息？", "将移除当前基准 APK 的渠道标记，请确认已保留原文件备份。",
            onClose = { confirm = false }, onDelete = model::removeApkChannel
        )
    }
}

private fun Modifier.dropBackground(dragging: Boolean): Modifier = drawBehind {
    val center = Offset(size.width / 2, size.height * .34f)
    val radius = CornerRadius(14.dp.toPx())
    drawRoundRect(
        Brush.radialGradient(
            listOf(if (dragging) Color(0xFFCFE5FF) else Color(0xFFE3EFFF), Color(0xFFF7FAFF)),
            center, size.maxDimension * .66f
        ), cornerRadius = radius
    )
    val step = 28.dp.toPx()
    val grid = Brush.radialGradient(listOf(Color(0x247AABFC), Color.Transparent), center, size.minDimension * .55f)
    for (i in -8..8) {
        val x = center.x + i * step
        val y = center.y + i * step
        drawLine(grid, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
        drawLine(grid, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
    }
    drawRoundRect(
        if (dragging) Ink.blue else Color(0xFF99BDFF), cornerRadius = radius,
        style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
    )
}

@Composable
private fun DropArea(
    stage: Stage, path: String, linked: Boolean, enabled: Boolean, onSelect: (String) -> Unit,
    narrow: Boolean, modifier: Modifier
) {
    var dragging by remember { mutableStateOf(false) }
    val choose = fileChooser(path, onSelect)
    val drop = if (enabled) Modifier.fileDrop({ dragging = it }, onSelect).hand().clickable(onClick = choose) else Modifier
    BoxWithConstraints(
        modifier.clip(RoundedCornerShape(14.dp)).dropBackground(dragging && enabled).then(drop).padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        val art = painterResource("toolbox/${stage.image}.png")
        if (narrow) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(art, null, Modifier.fillMaxWidth(.33f).fillMaxHeight())
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    FileDetails(stage, path, linked, enabled, true, choose)
                }
            }
        } else {
            val imageHeight = (maxHeight - 142.dp).coerceIn(85.dp, 198.dp)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(art, null, Modifier.height(imageHeight).fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                FileDetails(stage, path, linked, enabled, false, choose)
            }
        }
    }
}

@Composable
private fun FileDetails(
    stage: Stage, path: String, linked: Boolean, enabled: Boolean, small: Boolean, choose: () -> Unit
) {
    val file = remember(path) { path.takeIf(String::isNotEmpty)?.let(::File) }
    val metadata by produceState("", file) {
        value = file?.let { withContext(Dispatchers.IO) { it.description() } }.orEmpty()
    }
    val title = when {
        file != null -> file.name
        linked -> if (stage == Stage.Sign) "使用加固后的 APK" else "使用签名后的 APK"
        else -> "拖入 APK 文件"
    }
    val detail = when {
        linked && file != null -> "当前文件 · 运行时由上一步传入"
        linked -> "运行时自动接收上一步的输出"
        file != null -> metadata
        else -> "或点击下方按钮选择文件"
    }
    if (file == null) {
        FileName(title, small)
    } else {
        Hint(path) { FileName(title, small) }
    }
    Spacer(Modifier.height(if (small) 3.dp else 7.dp))
    Text(detail, color = Ink.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
    Spacer(Modifier.height(if (small) 7.dp else 19.dp))
    when {
        linked -> Row(
            Modifier.height(if (small) 34.dp else 39.dp).background(Ink.soft, RoundedCornerShape(9.dp))
                .padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Glyph("layers", Ink.blue)
            Text("自动传递", color = Ink.blue)
        }
        file == null -> OutlineAction("folder", "选择文件", if (small) 34.dp else 39.dp, true, enabled, choose)
        else -> OutlineAction("swap", "更换文件", if (small) 34.dp else 39.dp, true, enabled, choose)
    }
}

@Composable
private fun FileName(title: String, small: Boolean) {
    // 桌面端的 MiddleEllipsis 可能退化为末尾截断，单独保留输出类型和扩展名。
    val suffix = listOf("_sign.apk", "_jiagu.apk", ".apk").firstOrNull { title.endsWith(it) }.orEmpty()
    val size = if (small || title.length > 26) 16.sp else 19.sp
    Row(horizontalArrangement = Arrangement.Center) {
        Text(title.removeSuffix(suffix), Modifier.weight(1f, fill = false), color = Ink.title, fontSize = size,
            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (suffix.isNotEmpty()) Text(suffix, color = Ink.title, fontSize = size, fontWeight = FontWeight.SemiBold)
    }
}

private fun File.description(): String {
    val bytes = length()
    val size = when {
        !isFile -> "未找到文件"
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.ROOT, "%.1f MB", bytes / 1048576.0)
    }
    val dir = parent.orEmpty().replaceFirst(System.getProperty("user.home") + File.separator, "~" + File.separator)
    return if (dir.isEmpty()) size else "$size  ·  $dir"
}
