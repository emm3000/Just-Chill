package com.emm.justchill.core.ui.chips

import androidx.compose.ui.unit.Dp

const val CHIP_COLUMNS: Int = 2

data class ChipGridFit<Chip>(val chips: List<Chip>, val rowHeight: Int, val hasDrawings: Boolean) {

    // The last cell is not one of the chips: it opens the rest, or adds a new one.
    private val rowCount: Int = chips.size / CHIP_COLUMNS + 1

    fun heightWith(rowGap: Int): Int = rowHeight * rowCount + rowGap * (rowCount - 1)
}

fun <Chip> ChipTextMeasurer.gridOf(
    chips: List<Chip>,
    nameOf: (Chip) -> String,
    lastLabel: String,
    chipWidth: Int,
    drawingSize: Dp,
): ChipGridFit<Chip> {
    val names: List<String> = chips.map(nameOf)
    val hasDrawings: Boolean = names.all { name: String -> hasRoomForEveryWord(name, chipWidth, drawingSize) }
    val lastChipHeight: Int = heightOf(lastLabel, chipWidth, drawingSize)
    val chipHeights: List<Int> = names.map { name: String ->
        heightOf(name, chipWidth, drawingSize.takeIf { hasDrawings })
    }
    return ChipGridFit(
        chips = chips,
        rowHeight = (chipHeights + lastChipHeight).max(),
        hasDrawings = hasDrawings,
    )
}
