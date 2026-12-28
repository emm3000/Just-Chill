package com.emm.justchill.feature.home.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

@Composable
internal fun HalvesOrStack(columnGap: Dp, rowGap: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val width: Int = constraints.maxWidth
        val half: Int = (width - columnGap.roundToPx()) / 2
        val canShareRow: Boolean =
            measurables.all { item: Measurable -> item.maxIntrinsicWidth(Constraints.Infinity) <= half }
        val itemWidth: Int = if (canShareRow) half else width
        val items: List<Placeable> = measurables.map { item: Measurable ->
            item.measure(Constraints(minWidth = itemWidth, maxWidth = itemWidth))
        }
        val height: Int =
            if (canShareRow) items.maxOf(Placeable::height) else items.stackedHeight(rowGap.roundToPx())

        layout(width, height) {
            var x: Int = 0
            var y: Int = 0
            items.forEach { item: Placeable ->
                item.placeRelative(x, y)
                if (canShareRow) x = width - half else y += item.height + rowGap.roundToPx()
            }
        }
    }
}

private fun List<Placeable>.stackedHeight(gap: Int): Int = sumOf(Placeable::height) + gap * (size - 1)
