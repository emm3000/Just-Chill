package com.emm.justchill.core.ui.pad

import com.emm.justchill.core.ui.chips.ChipGridFit

private const val GAPS_AROUND_THE_GRID: Int = 2

// The chips take as many rows as fit, then a loose gap if there is room for it. The amount takes what is left.
internal class PadHeights(
    private val spareHeight: Int,
    private val shortestAmount: Int,
    private val tightGap: Int,
    private val looseGap: Int,
) {

    private val gridRoom: Int = (spareHeight - shortestAmount).coerceAtLeast(0)

    fun <Chip> fit(mostRowsFirst: List<ChipGridFit<Chip>>): PadFit<Chip> {
        val grid: ChipGridFit<Chip> = mostRowsFirst.firstOrNull { it.isWholeWith(tightGap) } ?: mostRowsFirst.last()
        val gap: Int = if (grid.isWholeWith(looseGap)) looseGap else tightGap
        val gapsAround: Int = gap * GAPS_AROUND_THE_GRID
        val gridHeight: Int = minOf(grid.heightWith(gap), gridRoom - gapsAround).coerceAtLeast(0)
        return PadFit(
            grid = grid,
            gap = gap,
            tallestAmount = (spareHeight - gapsAround - gridHeight).coerceAtLeast(shortestAmount),
            gridHeight = gridHeight,
        )
    }

    private fun ChipGridFit<*>.isWholeWith(gap: Int): Boolean = heightWith(gap) + gap * GAPS_AROUND_THE_GRID <= gridRoom
}
