package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

private val LabelTextWidth: Dp = 96.dp

@Composable
internal fun PropertyFrame(
    label: @Composable () -> Unit,
    value: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val iconRoom: Dp = spacing.s5 + spacing.s2

    Layout(
        contents = listOf(label, value),
        modifier = modifier,
        measurePolicy = { (labels: List<Measurable>, values: List<Measurable>), constraints ->
            val labelRoom: Int = (iconRoom + LabelTextWidth * fontScale).roundToPx()
            val valueLeft: Int = labelRoom + spacing.s2.roundToPx()
            val valueRoom: Int = constraints.maxWidth - valueLeft
            val narrowestValue: Int = values.maxOfOrNull { it.minIntrinsicWidth(Constraints.Infinity) } ?: 0
            val isLabelWiderThanValue: Boolean = valueRoom < labelRoom

            if (isLabelWiderThanValue || narrowestValue > valueRoom) {
                measureStacked(labels + values, constraints)
            } else {
                measureSideBySide(labels, values, constraints, labelRoom, valueLeft)
            }
        },
    )
}

private fun MeasureScope.measureStacked(lines: List<Measurable>, constraints: Constraints): MeasureResult {
    val loose: Constraints = constraints.copy(minWidth = 0, minHeight = 0)
    val placeables: List<Placeable> = lines.map { it.measure(loose) }
    val height: Int = placeables.sumOf(Placeable::height).coerceAtLeast(constraints.minHeight)

    return layout(constraints.maxWidth, height) {
        placeables.fold(0) { top: Int, placeable: Placeable ->
            placeable.placeRelative(0, top)
            top + placeable.height
        }
    }
}

private fun MeasureScope.measureSideBySide(
    labels: List<Measurable>,
    values: List<Measurable>,
    constraints: Constraints,
    labelRoom: Int,
    valueLeft: Int,
): MeasureResult {
    val loose: Constraints = constraints.copy(minWidth = 0, minHeight = 0)
    val labelPlaceables: List<Placeable> = labels.map { it.measure(loose.copy(maxWidth = labelRoom)) }
    val valuePlaceables: List<Placeable> = values.map {
        it.measure(loose.copy(maxWidth = constraints.maxWidth - valueLeft))
    }
    val height: Int = (labelPlaceables + valuePlaceables)
        .maxOf(Placeable::height)
        .coerceAtLeast(constraints.minHeight)

    return layout(constraints.maxWidth, height) {
        labelPlaceables.forEach { it.placeRelative(0, (height - it.height) / 2) }
        valuePlaceables.forEach { it.placeRelative(valueLeft, (height - it.height) / 2) }
    }
}

@PreviewAtom
@Composable
private fun PropertyFramePreview() {
    EmmTheme {
        PropertyFrame(
            label = { PropertyLabel(icon = Icons.Outlined.CalendarToday, label = "Fecha") },
            value = { PropertyValue(text = "Hoy, 25 de diciembre") },
            modifier = Modifier
                .fillMaxWidth()
                .background(LocalEmmColors.current.bg),
        )
    }
}
