package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
fun PropertyBlock(modifier: Modifier = Modifier, rows: @Composable () -> Unit) {
    Layout(content = rows, modifier = modifier) { measurables: List<Measurable>, constraints: Constraints ->
        val isStacked: Boolean = measurables.any { it.minIntrinsicWidth(Constraints.Infinity) > constraints.maxWidth }
        measurables
            .mapNotNull { it.parentData as? PropertyRowPlacement }
            .forEach { it.isStackedByBlock = isStacked }

        val placeables: List<Placeable> = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
        val height: Int = placeables.sumOf(Placeable::height).coerceAtLeast(constraints.minHeight)

        layout(constraints.maxWidth, height) {
            var top: Int = 0
            placeables.forEach { placeable: Placeable ->
                placeable.placeRelative(0, top)
                top += placeable.height
            }
        }
    }
}

@PreviewAtom
@Composable
private fun PropertyBlockPreview() {
    EmmTheme {
        PropertyBlock(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            PropertyRow(icon = Icons.Outlined.ArrowUpward, label = "Gastado") {
                PropertyValue(text = "S/\u00A030.00")
            }
            PropertyRow(icon = Icons.Outlined.DragHandle, label = "Neto") {
                PropertyValue(text = "+S/\u00A01,234,567.00", tone = AmountTone.Pos)
            }
        }
    }
}
