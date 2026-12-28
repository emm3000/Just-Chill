package com.emm.justchill.feature.transaction.capture.components

import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.feature.transaction.capture.selectableCategory
import com.emm.justchill.feature.transaction.categorychips.CHIP_COLUMNS
import com.emm.justchill.feature.transaction.categorychips.ChipGridFit
import com.emm.justchill.feature.transaction.categorychips.gridOf
import kotlin.test.Test
import kotlin.test.assertEquals

class PadRoomTest {

    private val five: ChipGridFit = gridOf(rows = 5)
    private val four: ChipGridFit = gridOf(rows = 4)
    private val three: ChipGridFit = gridOf(rows = 3)

    @Test
    fun `five rows stay while they fit to the pixel`() {
        assertEquals(PadFit(five, gap = 4, tallestAmount = 40, gridHeight = 256), fit(spareHeight = 304))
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
        assertEquals(124, fit(spareHeight = 412).tallestAmount)
    }

    @Test
    fun `three rows stay whole to the pixel`() {
        assertEquals(PadFit(three, gap = 4, tallestAmount = 40, gridHeight = 152), fit(spareHeight = 200))
    }

    @Test
    fun `under three rows the chips scroll`() {
        assertEquals(PadFit(three, gap = 4, tallestAmount = 40, gridHeight = 151), fit(spareHeight = 199))
    }

    @Test
    fun `the way to more categories takes a cell of its own`() {
        assertEquals(3, rowCountOf(categoryCount = 5))
        assertEquals(4, rowCountOf(categoryCount = 6))
        assertEquals(1, rowCountOf(categoryCount = 0))
    }

    private fun rowCountOf(categoryCount: Int): Int =
        ChipGridFit(categories(categoryCount), rowHeight = 1, hasDrawings = true).heightWith(rowGap = 0)

    private fun gridOf(rows: Int): ChipGridFit =
        ChipGridFit(categories(rows * CHIP_COLUMNS - 1), rowHeight = 48, hasDrawings = true)

    private fun categories(count: Int): List<SelectableCategory> =
        List(count) { index: Int -> selectableCategory("$index", "Category $index") }

    private fun fit(spareHeight: Int): PadFit =
        PadRoom(spareHeight, shortestAmount = 40, tightGap = 4, looseGap = 8).fit(listOf(five, four, three))
}
