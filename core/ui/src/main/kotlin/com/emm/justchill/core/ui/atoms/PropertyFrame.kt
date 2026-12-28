package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

private val LabelTextWidth: Dp = 96.dp
private const val FEWEST_LINES_THAT_STACK: Int = 3

@Composable
internal fun PropertyFrame(
    label: @Composable () -> Unit,
    value: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val placement: PropertyRowPlacement = remember { PropertyRowPlacement() }
    val policy: PropertyMeasurePolicy = remember(spacing) { PropertyMeasurePolicy(spacing, placement) }

    Layout(contents = listOf(label, value), modifier = modifier.then(placement), measurePolicy = policy)
}

private class PropertyMeasurePolicy(private val spacing: EmmSpacing, private val placement: PropertyRowPlacement) :
    MultiContentMeasurePolicy {

    override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
        val (labels: List<Measurable>, values: List<Measurable>) = measurables
        val valueLeft: Int = valueLeft()
        val isStacked: Boolean =
            placement.isStackedByBlock || values.any { !it.fitsWhole(room = constraints.maxWidth - valueLeft) }

        return if (isStacked) {
            measureStacked(labels + values, constraints, gap = spacing.s1.roundToPx())
        } else {
            measureSideBySide(labels, values, constraints, labelRoom(), valueLeft)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurables: List<List<IntrinsicMeasurable>>,
        height: Int,
    ): Int {
        val (_, values: List<IntrinsicMeasurable>) = measurables
        return valueLeft() + values.maxOf { it.minIntrinsicWidth(Constraints.Infinity) }
    }

    private fun Density.valueLeft(): Int = labelRoom() + spacing.s2.roundToPx()

    private fun Density.labelRoom(): Int = (spacing.s5 + spacing.s2 + LabelTextWidth * fontScale).roundToPx()
}

private fun IntrinsicMeasurable.fitsWhole(room: Int): Boolean = when {
    minIntrinsicWidth(Constraints.Infinity) > room -> false
    maxIntrinsicWidth(Constraints.Infinity) <= room -> true
    else -> wrapsInFewLines(room)
}

private fun IntrinsicMeasurable.wrapsInFewLines(room: Int): Boolean {
    val oneLine: Int = minIntrinsicHeight(Constraints.Infinity)
    val wrapped: Int = minIntrinsicHeight(room)

    return wrapped > oneLine && wrapped < oneLine * FEWEST_LINES_THAT_STACK
}

private fun MeasureScope.measureStacked(lines: List<Measurable>, constraints: Constraints, gap: Int): MeasureResult {
    val loose: Constraints = constraints.copy(minWidth = 0, minHeight = 0)
    val placeables: List<Placeable> = lines.map { it.measure(loose) }
    val height: Int = (placeables.sumOf(Placeable::height) + gap * placeables.lastIndex)
        .coerceAtLeast(constraints.minHeight)

    return layout(constraints.maxWidth, height) {
        var top: Int = 0
        placeables.forEach { placeable: Placeable ->
            placeable.placeRelative(0, top)
            top += placeable.height + gap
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
