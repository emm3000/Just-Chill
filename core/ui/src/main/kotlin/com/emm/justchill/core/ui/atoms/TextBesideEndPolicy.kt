package com.emm.justchill.core.ui.atoms

import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

// A Row breaks a long word to keep it beside the amount. This puts the amount under the text instead,
// as in "Supermercado" with S/ 9,999,999.99 at font scale 1.3. An amount keeps its one line and is never
// narrowed; controls can wrap, so they are measured within the width of the row.
internal data class TextBesideEndPolicy(private val gap: Dp, private val canEndWrap: Boolean) : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val text: Measurable = measurables.first()
        val endLimit: Constraints = if (canEndWrap) constraints.copy(minWidth = 0, minHeight = 0) else Constraints()
        val end: Placeable? = measurables.getOrNull(1)?.measure(endLimit)
        val endRoom: Int = if (end == null) 0 else end.width + gap.roundToPx()
        val besideEnd: Int = constraints.maxWidth - endRoom
        val isBeside: Boolean = text.minIntrinsicWidth(Constraints.Infinity) <= besideEnd

        return if (end == null || isBeside) {
            placeBeside(text.measure(Constraints(maxWidth = besideEnd)), end, constraints)
        } else {
            placeUnder(text.measure(Constraints(maxWidth = constraints.maxWidth)), end, constraints)
        }
    }

    private fun MeasureScope.placeBeside(text: Placeable, end: Placeable?, constraints: Constraints): MeasureResult {
        val width: Int = constraints.maxWidth
        val height: Int = maxOf(text.height, end?.height ?: 0, constraints.minHeight)

        return layout(width, height) {
            text.placeRelative(0, (height - text.height) / 2)
            end?.placeRelative(width - end.width, (height - end.height) / 2)
        }
    }

    private fun MeasureScope.placeUnder(text: Placeable, end: Placeable, constraints: Constraints): MeasureResult =
        layout(constraints.maxWidth, maxOf(text.height + end.height, constraints.minHeight)) {
            text.placeRelative(0, 0)
            end.placeRelative(constraints.maxWidth - end.width, text.height)
        }
}
