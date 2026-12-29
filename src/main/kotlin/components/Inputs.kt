package components

import androidx.compose.foundation.*
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import utils.openFilePicker
import java.awt.Frame
import java.io.File
import java.net.URI

internal val LocalPickerOwner = staticCompositionLocalOf<Frame?> { null }

@Composable
internal fun fileChooser(path: String, onSelected: (String) -> Unit): () -> Unit {
    val owner = LocalPickerOwner.current
    return { owner.openFilePicker(path, onSelected) }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun Modifier.fileDrop(onHover: (Boolean) -> Unit, onSelected: (String) -> Unit): Modifier {
    val hover by rememberUpdatedState(onHover)
    val select by rememberUpdatedState(onSelected)
    val target = remember {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) = hover(true)
            override fun onExited(event: DragAndDropEvent) = hover(false)
            override fun onEnded(event: DragAndDropEvent) = hover(false)

            override fun onDrop(event: DragAndDropEvent): Boolean {
                hover(false)
                val path = (event.dragData() as? DragData.FilesList)?.readFiles()?.firstOrNull() ?: return false
                select(runCatching { File(URI(path)).absolutePath }.getOrDefault(path))
                return true
            }
        }
    }
    return dragAndDropTarget({ it.dragData() is DragData.FilesList }, target)
}

@Composable
internal fun Label(text: String, small: Boolean = true) {
    Text(text, color = Ink.text, fontSize = if (small) 13.sp else 14.sp,
        fontWeight = FontWeight.Medium, maxLines = 1)
}

@Composable
internal fun Field(
    label: String, icon: String, value: String, onChange: (String) -> Unit, height: Dp,
    modifier: Modifier = Modifier, secret: Boolean = false, placeholder: String = "请输入$label",
    labelAction: (@Composable () -> Unit)? = null,
    onFile: ((String) -> Unit)? = null
) {
    var visible by remember(label) { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(9.dp)
    val size = if (height >= 42.dp) 14.sp else 13.sp
    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (height >= 42.dp) 10.dp else 7.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label(label, height < 42.dp)
            labelAction?.invoke()
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val drop = if (onFile != null) Modifier.fileDrop({ dragging = it }, onFile) else Modifier
            Row(
                Modifier.weight(1f).height(height).then(drop)
                    .background(if (dragging) Ink.soft else Color.White, shape)
                    .border(1.dp, if (focused || dragging) Ink.blue else Ink.border, shape)
                    .padding(start = 11.dp, end = if (secret) 5.dp else 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Glyph(icon, Ink.hint, 17.dp)
                BasicTextField(
                    value, onChange, Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = label },
                    textStyle = TextStyle(
                        color = Ink.text, fontSize = size,
                        letterSpacing = if (secret && !visible) 1.6.sp else 0.sp
                    ),
                    cursorBrush = SolidColor(Ink.blue), singleLine = true,
                    visualTransformation = if (secret && !visible) PasswordVisualTransformation() else VisualTransformation.None,
                    interactionSource = interaction,
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (value.isEmpty()) Text(placeholder, color = Ink.hint, fontSize = size, maxLines = 1)
                            inner()
                        }
                    }
                )
                if (secret) {
                    SmallAction(if (visible) "hidden" else "eye",
                        (if (visible) "隐藏" else "显示") + label, iconOnly = true) { visible = !visible }
                }
            }
            if (onFile != null) {
                OutlineAction("folder", "浏览", height, onClick = fileChooser(value, onFile))
            }
        }
    }
}
