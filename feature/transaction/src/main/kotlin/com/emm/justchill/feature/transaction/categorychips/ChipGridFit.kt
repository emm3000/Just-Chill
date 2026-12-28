package com.emm.justchill.feature.transaction.categorychips

import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.presentation.category.SelectableCategory

internal const val CHIP_COLUMNS: Int = 2

internal const val MORE_LABEL: String = "Más"

internal data class ChipGridFit(
    val categories: List<SelectableCategory>,
    val rowHeight: Int,
    val hasDrawings: Boolean,
) {

    private val rowCount: Int = categories.size / CHIP_COLUMNS + 1

    fun heightWith(rowGap: Int): Int = rowHeight * rowCount + rowGap * (rowCount - 1)
}

internal fun ChipTextRoom.gridOf(categories: List<SelectableCategory>, chipWidth: Int, drawingSize: Dp): ChipGridFit {
    val names: List<String> = categories.map(SelectableCategory::name)
    val hasDrawings: Boolean = names.all { name: String -> hasRoomForEveryWord(name, chipWidth, drawingSize) }
    return ChipGridFit(
        categories = categories,
        rowHeight = (names + MORE_LABEL).maxOf { name: String ->
            heightOf(name, chipWidth, drawingSize.takeIf { hasDrawings })
        },
        hasDrawings = hasDrawings,
    )
}
