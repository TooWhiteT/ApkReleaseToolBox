package components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.collections.forEach
import kotlin.math.max

// 流式布局Composable
@Composable
fun FlowLayout(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp,
    content: @Composable () -> Unit
) {
    Layout(
        modifier = modifier,
        content = content
    ) { measurables, constraints ->
        val placeables = measurables.map { measurable ->
            measurable.measure(constraints)
        }

        var currentRowWidth = 0
        var currentRowHeight = 0
        var totalHeight = 0
        val rows = mutableListOf<List<Placeable>>()
        var currentRow = mutableListOf<Placeable>()

        placeables.forEach { placeable ->
            val itemWidth = placeable.width + horizontalSpacing.roundToPx()

            if (currentRowWidth + itemWidth > constraints.maxWidth && currentRow.isNotEmpty()) {
                // 换行
                rows.add(currentRow.toList())
                totalHeight += currentRowHeight + verticalSpacing.roundToPx()
                currentRow.clear()
                currentRowWidth = 0
                currentRowHeight = 0
            }

            currentRow.add(placeable)
            currentRowWidth += itemWidth
            currentRowHeight = max(currentRowHeight, placeable.height)
        }

        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
            totalHeight += currentRowHeight
        }

        layout(constraints.maxWidth, totalHeight) {
            var yPosition = 0

            rows.forEach { row ->
                var xPosition = 0
                val rowHeight = row.maxOfOrNull { it.height } ?: 0

                row.forEach { placeable ->
                    placeable.placeRelative(
                        x = xPosition,
                        y = yPosition + (rowHeight - placeable.height) / 2
                    )
                    xPosition += placeable.width + horizontalSpacing.roundToPx()
                }

                yPosition += rowHeight + verticalSpacing.roundToPx()
            }
        }
    }
}