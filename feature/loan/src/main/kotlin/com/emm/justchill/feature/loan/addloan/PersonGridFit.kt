package com.emm.justchill.feature.loan.addloan

internal const val CHIP_COLUMNS: Int = 2

internal data class PersonGridFit(val people: List<String>, val rowHeight: Int, val hasInitials: Boolean) {

    private val rowCount: Int = people.size / CHIP_COLUMNS + 1

    fun heightWith(rowGap: Int): Int = rowHeight * rowCount + rowGap * (rowCount - 1)
}
