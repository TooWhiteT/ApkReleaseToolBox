package components

import UiViewModel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.History
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bean.LogMessageBean
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import java.io.File

@Composable
internal fun ConfigurationPanel(
    model: UiViewModel, stage: Stage, auto: Boolean, running: Boolean, compact: Boolean, modifier: Modifier
) {
    var guide by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val validation by remember(model, auto) { model.validationChanges() }.collectAsState(model.checkInfo())

    Panel(modifier) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val tight = maxWidth < 550.dp
            Column(Modifier.fillMaxSize().padding(
                horizontal = if (tight || compact) 20.dp else 28.dp,
                vertical = if (compact) 18.dp else 24.dp
            )) {
                Row(Modifier.fillMaxWidth().height(30.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Heading("sliders", stage.heading)
                    SmallAction("book", "配置说明") { guide = true }
                }
                Column(
                    Modifier.fillMaxWidth().weight(1f).padding(vertical = if (compact) 10.dp else 16.dp),
                    verticalArrangement = if (stage == Stage.Protect) Arrangement.SpaceEvenly else Arrangement.SpaceAround
                ) {
                    when (stage) {
                        Stage.Protect -> ProtectionFields(model, if (compact) 40.dp else 44.dp)
                        Stage.Sign -> SigningFields(model, if (compact) 36.dp else 39.dp)
                        Stage.Channels -> ChannelFields(model, if (compact) 36.dp else 39.dp)
                    }
                }
                Divider(color = Ink.divider)
                Spacer(Modifier.height(if (compact) 16.dp else 20.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    val status = when {
                        running -> "任务执行中"
                        !validation.first -> validation.second
                        auto -> "加固 → 签名 → 渠道生成"
                        else -> "配置就绪"
                    }
                    Status(status, validation.first, running, Modifier.weight(1f))
                    PrimaryAction(
                        when {
                            running -> "停止任务"
                            auto -> "启动流水线"
                            else -> stage.action
                        }, stop = running, compact = compact || tight
                    ) {
                        if (running) {
                            model.stopTask()
                        } else {
                            val (valid, message) = model.checkInfo()
                            if (valid) model.startTask() else error = message
                        }
                    }
                }
            }
        }
    }
    if (guide) MessageDialog("${stage.heading}说明", stage.instructions(), onClose = { guide = false })
    error?.let { MessageDialog("请检查配置", it, onClose = { error = null }) }
}

// 表单变化仅触发重检；是否可以执行始终由 ViewModel（含自动传递规则）决定。
private fun UiViewModel.validationChanges() = combine(
    listOf<StateFlow<Any?>>(
        tabIndex, needApkProtectPath, apkProtectShellPath, baiduAKEY, baiduSKEY,
        signTargetApkPath, signShellPath, keyStrokeFilePath, strokePassword, keyAlias, keyPassword,
        signV1State, signV2State, signV3State, signV4State,
        baseApkPath, vasDollyJarPath, mode, singleChannelName, channelArrays, channelFilePath, fixedChannels
    )
) { checkInfo() }.distinctUntilChanged()

@Composable
private fun PathField(
    title: String, path: StateFlow<String>, onChange: (String) -> Unit, height: Dp,
    icon: String = "terminal", onFile: (String) -> Unit = onChange
) {
    Field(title, icon, path.collectAsState().value, onChange, height,
        placeholder = "选择或拖入文件", onFile = onFile)
}

@Composable
private fun ProtectionFields(model: UiViewModel, height: Dp) {
    PathField("百度加固脚本", model.apkProtectShellPath, model::updateApkProtectShellPath, height) {
        model.updateApkProtectShellPath(it)
        model.insertMsg(LogMessageBean(message = "加固脚本路径: $it"))
    }
    Field("AKey", "key", model.baiduAKEY.collectAsState().value, { model.updateAkey(it.trim()) }, height, secret = true)
    Field("SKey", "lock", model.baiduSKEY.collectAsState().value, { model.updateSkey(it.trim()) }, height, secret = true)
}

@Composable
private fun SigningFields(model: UiViewModel, height: Dp) {
    PathField("签名工具 · apksigner", model.signShellPath, model::upSignShellPath, height) {
        model.upSignShellPath(it)
        model.insertMsg(LogMessageBean(message = "签名脚本路径: $it"))
    }
    val path by model.keyStrokeFilePath.collectAsState()
    val alias by model.keyAlias.collectAsState()
    Field("密钥库文件 · KeyStore", "key", path, model::upKeyStrokeFilePath, height,
        placeholder = "选择或拖入文件", labelAction = { SignHistoryMenu(model) },
        onFile = { model.selectKeyStore(it) })
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // 切换密钥库或别名时重新隐藏密码，别名输入框本身保留焦点。
        key(path, alias) {
            Field("密钥库密码", "lock", model.strokePassword.collectAsState().value, model::upStrokePassword,
                height, Modifier.weight(1f), secret = true, placeholder = "密码")
        }
        Field("密钥别名", "key", alias, model::upKeyAlias,
            height, Modifier.weight(1f), placeholder = "Key Alias")
        key(path, alias) {
            Field("密钥密码", "lock", model.keyPassword.collectAsState().value, model::upKeyPassword,
                height, Modifier.weight(1f), secret = true, placeholder = "密码")
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("签名版本")
            Text("可多选", fontSize = 12.sp, color = Ink.muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CheckTile("V1", model.signV1State.collectAsState().value, Modifier.weight(1f), onChange = model::upSignV1State)
            CheckTile("V2", model.signV2State.collectAsState().value, Modifier.weight(1f), onChange = model::upSignV2State)
            CheckTile("V3", model.signV3State.collectAsState().value, Modifier.weight(1f), onChange = model::upSignV3State)
            CheckTile("V4", model.signV4State.collectAsState().value, Modifier.weight(1f), onChange = model::upSignV4State)
        }
    }
}

@Composable
private fun SignHistoryMenu(model: UiViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val entries by model.signHistory.collectAsState()
    val path by model.keyStrokeFilePath.collectAsState()
    val alias by model.keyAlias.collectAsState()
    Box {
        Row(
            Modifier.hand().clickable(role = Role.Button) { expanded = true }.height(22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Outlined.History, null, Modifier.size(15.dp), Ink.blue)
            Text("签名历史", color = Ink.blue, fontSize = 13.sp)
            Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(16.dp), Ink.blue)
        }
        DropdownMenu(
            expanded, onDismissRequest = { expanded = false },
            modifier = Modifier.width(328.dp).heightIn(max = 310.dp)
        ) {
            if (entries.isEmpty()) {
                Text("签名验证成功后，密钥库会显示在这里", Modifier.padding(16.dp),
                    color = Ink.muted, fontSize = 13.sp)
            }
            entries.forEach { entry ->
                val selected = path == entry.path && alias == entry.alias
                DropdownMenuItem(onClick = {
                    expanded = false
                    model.selectKeyStore(entry.path, entry)
                }, modifier = Modifier.hand().height(58.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${File(entry.path).name} · ${entry.alias}", fontSize = 14.sp,
                            fontWeight = FontWeight.Medium, color = if (selected) Ink.blue else Ink.title,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(entry.path, fontSize = 12.sp, color = Ink.muted,
                            maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelFields(model: UiViewModel, height: Dp) {
    val mode by model.mode.collectAsState()
    PathField("VasDolly 工具", model.vasDollyJarPath, model::upVasDollyJarPath, height)
    ChannelModeSelector(mode, model::upMode)
    when (mode) {
        1 -> Field("渠道名（用逗号分隔）", "list", model.channelArrays.collectAsState().value.joinToString(","),
            { model.upChannels(it.split(",").toMutableList()) }, height, placeholder = "输入多个渠道名")
        2 -> PathField("渠道列表文件", model.channelFilePath, model::upChannelFilePath, height, "list")
        3 -> FixedChannels(model, compact = height < 39.dp)
        else -> Field("渠道名", "layers", model.singleChannelName.collectAsState().value,
            model::upSingleChannel, height)
    }
    if (mode == 0) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val warning = Color(0xFFAD6414)
            Glyph("info", warning, 16.dp)
            Text("单渠道会直接写入基准 APK，请保留原文件备份。", color = warning, fontSize = 13.sp)
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Hint("FastMode 会跳过强校验") {
                Toggle("快速模式", model.isFastMode.collectAsState().value, onCheckedChange = model::upFastMode)
            }
            Toggle("多线程", model.isMultiThreaded.collectAsState().value, onCheckedChange = model::upMultiThreaded)
        }
    }
}

private fun Stage.instructions() = when (this) {
    Stage.Protect -> "选择适用于当前系统的百度加固命令行脚本。\n\n在百度加固控制台的「帐户信息 → 个人中心」查看 AKey 和 SKey。\n\n加固文件保存在原 APK 所在目录，文件名会增加 _jiagu 后缀。"
    Stage.Sign -> "选择 Android SDK 的 build-tools 目录中的 apksigner 和密钥库文件。\n\n填写密钥库密码、密钥别名和对应的密钥密码，至少选择一个签名版本。签名在副本上完成，随后自动验证。\n\n验证成功后，可从「签名历史」切换密钥库和别名。文件改名或移动后，重新选择文件即可按内容匹配并回填密码。"
    Stage.Channels -> "选择基准 APK 和 VasDolly.jar。单渠道直接写回基准包，其他模式在基准包所在目录生成渠道包。\n\n在「固定渠道」中点击「编辑渠道」可增删渠道或修改名称和 Value。悬停查看实际写入值，勾选状态自动保存。\n\n快速模式会跳过强校验。批量生成可启用多线程。\n\n关闭自动传递后可选择本地基准包并查看或删除渠道、查看签名方式。"
}

@Composable
internal fun MessageDialog(title: String, message: String, onClose: () -> Unit, onDelete: (() -> Unit)? = null) {
    AlertDialog(
        onDismissRequest = onClose,
        shape = RoundedCornerShape(18.dp),
        backgroundColor = Color.White,
        title = { Text(title, color = Ink.title, fontWeight = FontWeight.SemiBold, fontSize = 18.sp) },
        text = { Text(message, color = Ink.text, fontSize = 14.sp, lineHeight = 23.sp) },
        buttons = {
            Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.End) {
                if (onDelete != null) TextButton(onClick = onClose) { Text("取消", color = Ink.muted) }
                Button(
                    onClick = { onClose(); onDelete?.invoke() },
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = if (onDelete == null) Ink.blue else Ink.danger, contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(9.dp)
                ) { Text(if (onDelete == null) "知道了" else "删除渠道") }
            }
        }
    )
}
