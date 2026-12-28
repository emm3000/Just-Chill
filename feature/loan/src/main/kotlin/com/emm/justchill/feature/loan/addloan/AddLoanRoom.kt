package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.feature.loan.personchooser.PersonGridFit
private const val GAPS_AROUND_THE_GRID: Int = 2

internal class AddLoanRoom(
    private val spareHeight: Int,
    private val shortestAmount: Int,
    private val tightGap: Int,
    private val looseGap: Int,
) {

    private val gridRoom: Int = (spareHeight - shortestAmount).coerceAtLeast(0)

    fun fit(mostRowsFirst: List<PersonGridFit>): AddLoanFit {
        val grid: PersonGridFit = mostRowsFirst.firstOrNull { it.isWholeWith(tightGap) } ?: mostRowsFirst.last()
        val gap: Int = if (grid.isWholeWith(looseGap)) looseGap else tightGap
        val gapsAround: Int = gap * GAPS_AROUND_THE_GRID
        val gridHeight: Int = minOf(grid.heightWith(gap), gridRoom - gapsAround).coerceAtLeast(0)
        return AddLoanFit(
            grid = grid,
            gap = gap,
            tallestAmount = (spareHeight - gapsAround - gridHeight).coerceAtLeast(shortestAmount),
            gridHeight = gridHeight,
        )
    }

    private fun PersonGridFit.isWholeWith(gap: Int): Boolean = heightWith(gap) + gap * GAPS_AROUND_THE_GRID <= gridRoom
}
