package com.emm.justchill.feature.transaction.capture.components

internal data class PadFit(val grid: ChipGridFit, val rowGap: Int, val tallestAmount: Int, val gridHeight: Int)

internal class PadRoom(
    private val spareHeight: Int,
    private val shortestAmount: Int,
    private val tightRowGap: Int,
    private val looseRowGap: Int,
) {

    private val gridRoom: Int = (spareHeight - shortestAmount).coerceAtLeast(0)

    fun fit(mostRowsFirst: List<ChipGridFit>): PadFit {
        val grid: ChipGridFit = mostRowsFirst.firstOrNull { it.heightWith(tightRowGap) <= gridRoom }
            ?: mostRowsFirst.last()
        val rowGap: Int = if (grid.heightWith(looseRowGap) <= gridRoom) looseRowGap else tightRowGap
        val gridHeight: Int = minOf(grid.heightWith(rowGap), gridRoom)
        return PadFit(
            grid = grid,
            rowGap = rowGap,
            tallestAmount = shortestAmount + gridRoom - gridHeight,
            gridHeight = gridHeight,
        )
    }
}
