package components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import bean.SelectOption
import kotlin.collections.forEach

// 主要的多选组件
@Composable
fun FlexMultiSelectWidget(
    options: List<SelectOption>,
    onSelectionChanged: (List<SelectOption>) -> Unit,
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp,
    /**
     * 最多选择数
     */
    maxSelections: Int? = null
) {
    // 内部状态管理
    var selectList by remember { mutableStateOf(options) }

    // 当外部options改变时，同步内部状态
    LaunchedEffect(options) {
        selectList = options
    }

    FlowLayout(
        modifier = modifier,
        horizontalSpacing = horizontalSpacing,
        verticalSpacing = verticalSpacing
    ) {
        options.forEach { option ->
            SelectableChip(
                option = option,
                onSelectionChanged = { updatedOption ->
                    val currentSelectedCount = selectList.count { it.isSelected }

                    // 检查最大选择数量限制
                    if (maxSelections != null &&
                        updatedOption.isSelected &&
                        currentSelectedCount >= maxSelections) {
                        return@SelectableChip
                    }

                    val updatedOptions = selectList.map { opt ->
                        if (opt.id == updatedOption.id) updatedOption else opt
                    }
                    selectList = updatedOptions
                    onSelectionChanged(updatedOptions)
                }
            )
        }
    }
}