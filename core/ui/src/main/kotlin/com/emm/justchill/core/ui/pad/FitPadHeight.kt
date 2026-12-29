package com.emm.justchill.core.ui.pad

import com.emm.justchill.core.ui.chips.ChipGridFit

private const val GAPS_AROUND_THE_GRID: Int = 2

// The keys must never leave the window, so the chips give way first: they lose rows, and then they scroll.
internal fun <Chip> fitPadHeight(
    mostRowsFirst: List<ChipGridFit<Chip>>,
    spareHeight: Int,
    shortestAmount: Int,
    tightGap: Int,
    looseGap: Int,
): PadFit<Chip> {
    val gridRoom: Int = (spareHeight - shortestAmount).coerceAtLeast(0)
    val grid: ChipGridFit<Chip> = mostRowsFirst.firstOrNull { it.isWholeIn(gridRoom, tightGap) } ?: mostRowsFirst.last()
    val gap: Int = if (grid.isWholeIn(gridRoom, looseGap)) looseGap else tightGap
    val gapsAround: Int = gap * GAPS_AROUND_THE_GRID
    val gridHeight: Int = minOf(grid.heightWith(gap), gridRoom - gapsAround).coerceAtLeast(0)
    return PadFit(
        grid = grid,
        gap = gap,
        tallestAmount = (spareHeight - gapsAround - gridHeight).coerceAtLeast(shortestAmount),
        gridHeight = gridHeight,
    )
}

private fun ChipGridFit<*>.isWholeIn(gridRoom: Int, gap: Int): Boolean =
    heightWith(gap) + gap * GAPS_AROUND_THE_GRID <= gridRoom
