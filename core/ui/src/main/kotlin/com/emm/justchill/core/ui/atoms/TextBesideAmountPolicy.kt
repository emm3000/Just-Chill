package com.emm.justchill.core.ui.atoms

import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

internal data class TextBesideAmountPolicy(private val gap: Dp, private val canEndShrink: Boolean = false) :
    MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val text: Measurable = measurables.first()
        val endLimit: Constraints = if (canEndShrink) constraints.copy(minWidth = 0, minHeight = 0) else Constraints()
        val amount: Placeable? = measurables.getOrNull(1)?.measure(endLimit)
        val amountRoom: Int = if (amount == null) 0 else amount.width + gap.roundToPx()
        val besideAmount: Int = constraints.maxWidth - amountRoom
        val isBeside: Boolean = text.minIntrinsicWidth(Constraints.Infinity) <= besideAmount

        return if (amount == null || isBeside) {
            placeBeside(text.measure(Constraints(maxWidth = besideAmount)), amount, constraints.maxWidth)
        } else {
            placeUnder(text.measure(Constraints(maxWidth = constraints.maxWidth)), amount, constraints.maxWidth)
        }
    }

    private fun MeasureScope.placeBeside(text: Placeable, amount: Placeable?, width: Int): MeasureResult {
        val height: Int = maxOf(text.height, amount?.height ?: 0)

        return layout(width, height) {
            text.placeRelative(0, (height - text.height) / 2)
            amount?.placeRelative(width - amount.width, (height - amount.height) / 2)
        }
    }

    private fun MeasureScope.placeUnder(text: Placeable, amount: Placeable, width: Int): MeasureResult =
        layout(width, text.height + amount.height) {
            text.placeRelative(0, 0)
            amount.placeRelative(width - amount.width, text.height)
        }
}
