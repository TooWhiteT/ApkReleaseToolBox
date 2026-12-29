package components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object Ink {
    val blue = Color(0xFF2467FA)
    val background = Color(0xFFF3F6FC)
    val soft = Color(0xFFEFF5FF)
    val title = Color(0xFF152441)
    val text = Color(0xFF384962)
    val muted = Color(0xFF697B96)
    val hint = Color(0xFF8191AB)
    val border = Color(0xFFDCE4F0)
    val divider = Color(0xFFE9EEF6)
    val danger = Color(0xFFD93650)
    val green = Color(0xFF098769)
}

@Composable
internal fun ToolboxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colors = lightColors(
            primary = Ink.blue, secondary = Ink.blue, background = Ink.background,
            onBackground = Ink.title, onSurface = Ink.text, error = Ink.danger
        ),
        typography = Typography(body1 = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)),
        content = content
    )
}

@Composable
internal fun Panel(
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.shadow(4.dp, shape, ambientColor = Color(0x3328477D), spotColor = Color(0x3328477D))
            .background(Color.White, shape).border(1.dp, Color(0xFFE2E9F3), shape).clip(shape),
        content = content
    )
}

@Composable
internal fun Glyph(name: String, tint: Color, size: Dp = 18.dp, description: String? = null) {
    Icon(painterResource("toolbox/$name.svg"), description, Modifier.size(size), tint)
}

@Composable
internal fun Heading(icon: String, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Glyph(icon, Ink.blue, 21.dp)
        Text(title, color = Ink.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

internal fun Modifier.hand(enabled: Boolean = true): Modifier =
    if (enabled) pointerHoverIcon(PointerIcon.Hand) else this

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Hint(text: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    TooltipArea(
        tooltip = {
            Surface(
                shape = RoundedCornerShape(7.dp), color = Ink.title, elevation = 3.dp,
                modifier = Modifier.widthIn(max = 440.dp)
            ) {
                Text(text, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), Color.White, fontSize = 12.sp)
            }
        },
        modifier = modifier,
        content = content
    )
}

@Composable
internal fun SmallAction(
    icon: String, title: String, iconOnly: Boolean = false,
    enabled: Boolean = true, danger: Boolean = false, onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val color = when {
        !enabled -> Ink.hint.copy(alpha = .55f)
        !hovered -> Ink.muted
        danger -> Ink.danger
        else -> Ink.blue
    }
    val button = @Composable {
        Row(
            Modifier.height(30.dp).clip(RoundedCornerShape(7.dp))
                .background(if (hovered && enabled) Ink.soft else Color.Transparent)
                .hand(enabled).clickable(interactionSource = interaction, indication = LocalIndication.current,
                    enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = if (iconOnly) 7.dp else 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Glyph(icon, color, if (iconOnly) 18.dp else 16.dp, if (iconOnly) title else null)
            if (!iconOnly) Text(title, color = color, fontSize = 13.sp, maxLines = 1)
        }
    }
    if (iconOnly) Hint(title, content = button) else button()
}

@Composable
internal fun OutlineAction(
    icon: String, text: String, height: Dp = 39.dp,
    accent: Boolean = false, enabled: Boolean = true, onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val color = if (accent || hovered) Ink.blue else Ink.text
    val shape = RoundedCornerShape(9.dp)
    Row(
        Modifier.height(height).clip(shape)
            .background(if (hovered) Ink.soft else if (accent) Color.White else Color(0xFFFBFCFE))
            .border(1.dp, if (accent || hovered) Color(0xFFBDD5FF) else Ink.border, shape)
            .hand(enabled).clickable(interaction, LocalIndication.current, enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Glyph(icon, color, 17.dp)
        Text(text, color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
internal fun PrimaryAction(
    text: String, stop: Boolean = false, compact: Boolean = false, onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val gradient = Brush.horizontalGradient(listOf(Color(0xFF307BFF), Color(0xFF1C59F7)))
    val color = if (stop) Ink.danger else Color.White
    Row(
        Modifier.height(if (compact) 42.dp else 46.dp).widthIn(min = if (compact) 138.dp else 166.dp)
            .shadow(if (stop) 0.dp else 5.dp, shape, ambientColor = Ink.blue, spotColor = Ink.blue)
            .then(
                if (stop) Modifier.background(Color(0xFFFFF4F5)).border(1.dp, Color(0xFFFFCAD2), shape)
                else Modifier.background(gradient)
            )
            .hand().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Glyph(if (stop) "stop" else "play", color, 17.dp)
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
internal fun Toggle(
    title: String, checked: Boolean, large: Boolean = false, onCheckedChange: (Boolean) -> Unit
) {
    val width = if (large) 36.dp else 30.dp
    val height = if (large) 21.dp else 18.dp
    val padding = if (large) 3.dp else 2.dp
    val position by animateDpAsState(if (checked) width - height else 0.dp)
    val track by animateColorAsState(if (checked) Ink.blue else Color(0xFFC3CCDC))
    Row(
        Modifier.hand().toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (large) 10.dp else 8.dp)
    ) {
        Text(title, color = Ink.text, fontSize = if (large) 14.sp else 13.sp, maxLines = 1)
        Box(Modifier.size(width, height).background(track, CircleShape).padding(padding)) {
            Box(Modifier.offset(x = position).size(height - padding * 2).background(Color.White, CircleShape))
        }
    }
}

@Composable
internal fun Separator() {
    Spacer(Modifier.size(1.dp, 18.dp).background(Ink.border))
}

@Composable
internal fun Status(text: String, ready: Boolean, running: Boolean, modifier: Modifier) {
    val color = when {
        running -> Ink.blue
        ready -> Color(0xFF1AB983)
        else -> Ink.hint
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(16.dp).background(color.copy(alpha = .12f), CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(8.dp).background(color, CircleShape))
        }
        Text(text, color = Ink.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
