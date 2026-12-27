package com.emm.justchill.feature.report.components

import kotlin.test.Test
import kotlin.test.assertEquals

class BarRowArrangementTest {

    @Test
    fun `name, bar and figures share a line when the bar keeps its shortest length`() {
        assertEquals(BarRowArrangement.OneLine, arrange(widestName = 138))
    }

    @Test
    fun `the bar goes below before the name is cut`() {
        assertEquals(BarRowArrangement.BarBelow, arrange(widestName = 139))
    }

    @Test
    fun `the figures go below when the name fills the line`() {
        assertEquals(BarRowArrangement.FiguresBelow, arrange(widestName = 191))
    }

    private fun arrange(widestName: Int): BarRowArrangement = barRowArrangement(
        width = 300,
        widestName = widestName,
        figuresWidth = 98,
        gap = 12,
        shortestBar = 40,
    )
}
