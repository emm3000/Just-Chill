package com.emm.justchill.feature.transaction.capture.components

private const val GAPS_AROUND_THE_GRID: Int = 2

internal data class PadFit(val grid: ChipGridFit, val gap: Int, val tallestAmount: Int, val gridHeight: Int)

internal class PadRoom(
    private val spareHeight: Int,
    private val shortestAmount: Int,
    private val tightGap: Int,
    private val looseGap: Int,
) {

    private val gridRoom: Int = (spareHeight - shortestAmount).coerceAtLeast(0)

    fun fit(mostRowsFirst: List<ChipGridFit>): PadFit {
        val grid: ChipGridFit = mostRowsFirst.firstOrNull { it.isWholeWith(tightGap) } ?: mostRowsFirst.last()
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

    private fun ChipGridFit.isWholeWith(gap: Int): Boolean = heightWith(gap) + gap * GAPS_AROUND_THE_GRID <= gridRoom
}
