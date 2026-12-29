package com.emm.justchill.core.ui.chips

import androidx.compose.ui.unit.Dp

const val CHIP_COLUMNS: Int = 2

data class ChipGridFit<Chip>(val chips: List<Chip>, val rowHeight: Int, val hasDrawings: Boolean)

fun <Chip> ChipTextMeasurer.gridOf(
    chips: List<Chip>,
    nameOf: (Chip) -> String,
    lastLabel: String,
    chipWidth: Int,
    drawingSize: Dp,
): ChipGridFit<Chip> {
    val names: List<String> = chips.map(nameOf)
    val isEveryNameWholeBesideItsDrawing: Boolean =
        names.all { name: String -> hasRoomForEveryWord(name, chipWidth, drawingSize) }
    val lastChipHeight: Int = heightOf(lastLabel, chipWidth, drawingSize)
    val chipHeights: List<Int> = names.map { name: String ->
        heightOf(name, chipWidth, drawingSize.takeIf { isEveryNameWholeBesideItsDrawing })
    }
    return ChipGridFit(
        chips = chips,
        rowHeight = (chipHeights + lastChipHeight).max(),
        hasDrawings = isEveryNameWholeBesideItsDrawing,
    )
}
