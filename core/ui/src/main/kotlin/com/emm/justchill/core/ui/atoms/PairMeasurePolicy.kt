package com.emm.justchill.core.ui.atoms

import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

// A Row cannot put the second under the first when a label does not fit on one line. On one line each keeps
// the width of its label and half of what is left, so a long label beside a short one is not cut.
internal data class PairMeasurePolicy(private val gap: Dp, private val isAlwaysFilling: Boolean) : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val [first: Measurable, second: Measurable] = measurables
        val gapPx: Int = gap.roundToPx()
        val firstWidth: Int = first.maxIntrinsicWidth(Constraints.Infinity)
        val widthOnOneLine: Int = firstWidth + gapPx + second.maxIntrinsicWidth(Constraints.Infinity)

        if (widthOnOneLine > constraints.maxWidth) return measureStacked(first, second, constraints.maxWidth, gapPx)

        val isFilling: Boolean = isAlwaysFilling && constraints.hasBoundedWidth
        val width: Int = if (isFilling) constraints.maxWidth else maxOf(widthOnOneLine, constraints.minWidth)
        val firstShare: Int = firstWidth + (width - widthOnOneLine) / 2
        return measureOnOneLine(first, second, firstShare, width - gapPx - firstShare, gapPx)
    }

    private fun MeasureScope.measureOnOneLine(
        first: Measurable,
        second: Measurable,
        firstWidth: Int,
        secondWidth: Int,
        gapPx: Int,
    ): MeasureResult {
        val height: Int = maxOf(first.minIntrinsicHeight(firstWidth), second.minIntrinsicHeight(secondWidth))
        val firstPlaceable: Placeable = first.measure(Constraints.fixed(firstWidth, height))
        val secondPlaceable: Placeable = second.measure(Constraints.fixed(secondWidth, height))

        return layout(firstWidth + gapPx + secondWidth, height) {
            firstPlaceable.placeRelative(0, 0)
            secondPlaceable.placeRelative(firstWidth + gapPx, 0)
        }
    }

    private fun MeasureScope.measureStacked(
        first: Measurable,
        second: Measurable,
        width: Int,
        gapPx: Int,
    ): MeasureResult {
        val room: Constraints = Constraints.fixedWidth(width)
        val firstPlaceable: Placeable = first.measure(room)
        val secondPlaceable: Placeable = second.measure(room)

        return layout(width, firstPlaceable.height + gapPx + secondPlaceable.height) {
            firstPlaceable.placeRelative(0, 0)
            secondPlaceable.placeRelative(0, firstPlaceable.height + gapPx)
        }
    }
}
