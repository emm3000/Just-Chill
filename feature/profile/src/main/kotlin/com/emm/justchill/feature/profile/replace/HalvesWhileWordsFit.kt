package com.emm.justchill.feature.profile.replace

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

@Composable
internal fun HalvesWhileWordsFit(gap: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val width: Int = constraints.maxWidth
        val gapWidth: Int = gap.roundToPx()
        val half: Int = (width - gapWidth) / 2
        val isEveryWordWholeInAHalf: Boolean =
            measurables.all { item: Measurable -> item.minIntrinsicWidth(Constraints.Infinity) <= half }
        val itemWidth: Int = if (isEveryWordWholeInAHalf) half else width
        val sharedHeight: Int =
            if (isEveryWordWholeInAHalf) measurables.maxOf { it.minIntrinsicHeight(half) } else 0
        val items: List<Placeable> = measurables.map { item: Measurable ->
            item.measure(Constraints(minWidth = itemWidth, maxWidth = itemWidth, minHeight = sharedHeight))
        }
        val stackedHeight: Int = items.sumOf(Placeable::height) + gapWidth * (items.size - 1)

        layout(width, if (isEveryWordWholeInAHalf) sharedHeight else stackedHeight) {
            var x: Int = 0
            var y: Int = 0
            items.forEach { item: Placeable ->
                item.placeRelative(x, y)
                if (isEveryWordWholeInAHalf) x = width - half else y += item.height + gapWidth
            }
        }
    }
}
