package com.emm.justchill.feature.transaction.capture.components

import com.emm.justchill.core.presentation.category.SelectableCategory

internal const val CHIP_COLUMNS: Int = 2

internal data class ChipGridFit(
    val categories: List<SelectableCategory>,
    val rowHeight: Int,
    val hasDrawings: Boolean,
) {

    private val rowCount: Int = categories.size / CHIP_COLUMNS + 1

    fun heightWith(rowGap: Int): Int = rowHeight * rowCount + rowGap * (rowCount - 1)
}
