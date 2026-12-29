package com.emm.justchill.core.ui.pad

import com.emm.justchill.core.ui.chips.CHIP_COLUMNS
import com.emm.justchill.core.ui.chips.ChipGridFit
import kotlin.test.Test
import kotlin.test.assertEquals

class FitPadHeightTest {

    private val five: ChipGridFit<String> = gridOf(rows = 5)
    private val four: ChipGridFit<String> = gridOf(rows = 4)
    private val three: ChipGridFit<String> = gridOf(rows = 3)

    @Test
    fun `five rows stay while they fit to the pixel`() {
        assertEquals(PadFit(five, gap = 4, amountMaxHeight = 40, gridHeight = 256), fit(spareHeight = 304))
    }

    @Test
    fun `one pixel less takes a row away`() {
        assertEquals(four, fit(spareHeight = 303).grid)
    }

    @Test
    fun `the rows spread only when there is room for it`() {
        assertEquals(4, fit(spareHeight = 327).gap)
        assertEquals(8, fit(spareHeight = 328).gap)
    }

    @Test
    fun `what the rows leave goes to the amount`() {
        assertEquals(124, fit(spareHeight = 412).amountMaxHeight)
    }

    @Test
    fun `three rows stay whole to the pixel`() {
        assertEquals(PadFit(three, gap = 4, amountMaxHeight = 40, gridHeight = 152), fit(spareHeight = 200))
    }

    @Test
    fun `under three rows the chips scroll`() {
        assertEquals(PadFit(three, gap = 4, amountMaxHeight = 40, gridHeight = 151), fit(spareHeight = 199))
    }

    @Test
    fun `the way to more categories takes a cell of its own`() {
        assertEquals(3, rowCountOf(categoryCount = 5))
        assertEquals(4, rowCountOf(categoryCount = 6))
        assertEquals(1, rowCountOf(categoryCount = 0))
    }

    private fun rowCountOf(categoryCount: Int): Int =
        ChipGridFit(categories(categoryCount), rowHeight = 1, hasDrawings = true).heightWith(rowGap = 0)

    private fun gridOf(rows: Int): ChipGridFit<String> =
        ChipGridFit(categories(rows * CHIP_COLUMNS - 1), rowHeight = 48, hasDrawings = true)

    private fun categories(count: Int): List<String> = List(count) { index: Int -> "Category $index" }

    private fun fit(spareHeight: Int): PadFit<String> =
        fitPadHeight(listOf(five, four, three), spareHeight, amountMinHeight = 40, tightGap = 4, looseGap = 8)
}
