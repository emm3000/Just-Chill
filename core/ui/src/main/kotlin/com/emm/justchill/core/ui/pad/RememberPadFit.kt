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
    // One cell of the last row is kept for the chip that lastLabel names.
    val mostRowsFirst: List<List<Chip>> =
        (MOST_ROWS downTo FEWEST_ROWS).map { rows: Int -> chipsFor(rows * CHIP_COLUMNS - 1) }

    return remember(mostRowsFirst, constraints, text, dateLabel, promptAndNoticeHeight) {
        with(density) {
            val chipWidth: Int = (constraints.maxWidth - spacing.s2.roundToPx()) / CHIP_COLUMNS
            val optionsHeight: Int = text.heightOf(dateLabel, constraints.maxWidth, drawingSize = null)
            // The spacers and paddings that PadBody and AddLoanBody draw: change them together.
            val gaps: Int = spacing.s1.roundToPx() * 2 + spacing.s3.roundToPx()
            val fixedHeight: Int = gaps + optionsHeight + promptAndNoticeHeight + ShortestKeypadHeight.roundToPx()

            val grids: List<ChipGridFit<Chip>> = mostRowsFirst.map { chips: List<Chip> ->
                text.gridOf(chips, nameOf, lastLabel, chipWidth, drawingSize)
            }

            fitPadHeight(
                mostRowsFirst = grids,
                spareHeight = constraints.maxHeight - fixedHeight,
                shortestAmount = spacing.s10.roundToPx(),
                tightGap = spacing.s1.roundToPx(),
                looseGap = spacing.s2.roundToPx(),
            )
        }
    }
}
