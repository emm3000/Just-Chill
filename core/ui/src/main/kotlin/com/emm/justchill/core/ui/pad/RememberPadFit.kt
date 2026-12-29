package com.emm.justchill.core.ui.pad

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.atoms.ShortestKeypadHeight
import com.emm.justchill.core.ui.chips.CHIP_COLUMNS
import com.emm.justchill.core.ui.chips.ChipGridFit
import com.emm.justchill.core.ui.chips.ChipTextMeasurer
import com.emm.justchill.core.ui.chips.gridOf
import com.emm.justchill.core.ui.chips.rememberChipTextMeasurer
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

private const val MOST_ROWS: Int = 5
private const val FEWEST_ROWS: Int = 3

@Composable
fun <Chip> BoxWithConstraintsScope.rememberPadFit(
    chipsFor: (chipCount: Int) -> List<Chip>,
    nameOf: (Chip) -> String,
    lastLabel: String,
    drawingSize: Dp,
    dateLabel: String,
    promptAndNoticeHeight: Int,
): PadFit<Chip> {
    val text: ChipTextMeasurer = rememberChipTextMeasurer()
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val density: Density = LocalDensity.current
    val mostRowsFirst: List<List<Chip>> =
        (MOST_ROWS downTo FEWEST_ROWS).map { rows: Int -> chipsFor(rows * CHIP_COLUMNS - CELLS_OF_THE_LAST_LABEL) }

    return remember(mostRowsFirst, constraints, text, dateLabel, promptAndNoticeHeight) {
        with(density) {
            val chipWidth: Int = (constraints.maxWidth - spacing.s2.roundToPx()) / CHIP_COLUMNS
            val dateChipHeight: Int = text.heightOf(dateLabel, constraints.maxWidth, drawingSize = null)
            val gaps: Int = spacing.overPadAmount.roundToPx() +
                spacing.underPadOptions.roundToPx() +
                spacing.overPadKeys.roundToPx()
            val fixedHeight: Int = gaps + dateChipHeight + promptAndNoticeHeight + ShortestKeypadHeight.roundToPx()

            val grids: List<ChipGridFit<Chip>> = mostRowsFirst.map { chips: List<Chip> ->
                text.gridOf(chips, nameOf, lastLabel, chipWidth, drawingSize)
            }

            fitPadHeight(
                mostRowsFirst = grids,
                spareHeight = constraints.maxHeight - fixedHeight,
                amountMinHeight = spacing.s10.roundToPx(),
                tightGap = spacing.s1.roundToPx(),
                looseGap = spacing.s2.roundToPx(),
            )
        }
    }
}
