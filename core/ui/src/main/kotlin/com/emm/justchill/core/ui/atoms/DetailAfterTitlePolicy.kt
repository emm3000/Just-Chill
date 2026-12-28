package com.emm.justchill.core.ui.atoms

import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset

internal data class DetailAfterTitlePolicy(private val gap: Dp) : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val title: Measurable = measurables.first()
        val detail: Placeable = measurables.getOrNull(1)?.measure(Constraints())
            ?: return placeAlone(title.measure(constraints))
        val besideDetail: Constraints = constraints.offset(horizontal = -detail.width - gap.roundToPx())
        val isBeside: Boolean = title.minIntrinsicWidth(Constraints.Infinity) <= besideDetail.maxWidth

        return if (isBeside) {
            placeBeside(title.measure(besideDetail), detail)
        } else {
            placeUnder(title.measure(constraints), detail)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables.sumOf { it.minIntrinsicWidth(height) } + gap.roundToPx() * (measurables.size - 1)

    private fun MeasureScope.placeAlone(title: Placeable): MeasureResult =
        layout(title.width, title.height) { title.placeRelative(0, 0) }

    private fun MeasureScope.placeBeside(title: Placeable, detail: Placeable): MeasureResult {
        val detailTop: Int = title[LastBaseline] - detail[FirstBaseline]
        val detailLeft: Int = title.width + gap.roundToPx()

        return layout(detailLeft + detail.width, maxOf(title.height, detailTop + detail.height)) {
            title.placeRelative(0, 0)
            detail.placeRelative(detailLeft, detailTop)
        }
    }

    private fun MeasureScope.placeUnder(title: Placeable, detail: Placeable): MeasureResult =
        layout(maxOf(title.width, detail.width), title.height + detail.height) {
            title.placeRelative(0, 0)
            detail.placeRelative(0, title.height)
        }
}
