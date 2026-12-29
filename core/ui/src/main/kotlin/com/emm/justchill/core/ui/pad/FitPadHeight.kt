package com.emm.justchill.core.ui.pad

import com.emm.justchill.core.ui.chips.CHIP_COLUMNS
import com.emm.justchill.core.ui.chips.ChipGridFit
import kotlin.math.ceil

internal const val CELLS_OF_THE_LAST_LABEL: Int = 1

private const val GAPS_AROUND_THE_GRID: Int = 2

internal fun <Chip> fitPadHeight(
    mostRowsFirst: List<ChipGridFit<Chip>>,
    spareHeight: Int,
    amountMinHeight: Int,
    tightGap: Int,
    looseGap: Int,
): PadFit<Chip> {
    val gridRoom: Int = (spareHeight - amountMinHeight).coerceAtLeast(0)
    val grid: ChipGridFit<Chip> = mostRowsFirst.firstOrNull { it.isWholeIn(gridRoom, tightGap) } ?: mostRowsFirst.last()
    val gap: Int = if (grid.isWholeIn(gridRoom, looseGap)) looseGap else tightGap
    val gapsAround: Int = gap * GAPS_AROUND_THE_GRID
    val gridHeight: Int = minOf(grid.heightWith(gap), gridRoom - gapsAround).coerceAtLeast(0)
    return PadFit(
        grid = grid,
        gap = gap,
        amountMaxHeight = (spareHeight - gapsAround - gridHeight).coerceAtLeast(amountMinHeight),
        gridHeight = gridHeight,
    )
}

private fun ChipGridFit<*>.isWholeIn(gridRoom: Int, gap: Int): Boolean =
    heightWith(gap) + gap * GAPS_AROUND_THE_GRID <= gridRoom

internal fun ChipGridFit<*>.heightWith(rowGap: Int): Int = rowHeight * rowCount + rowGap * (rowCount - 1)

private val ChipGridFit<*>.rowCount: Int
    get() = ceil((chips.size + CELLS_OF_THE_LAST_LABEL) / CHIP_COLUMNS.toFloat()).toInt()
