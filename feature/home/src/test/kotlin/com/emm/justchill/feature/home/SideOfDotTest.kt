package com.emm.justchill.feature.home

import kotlin.test.Test
import kotlin.test.assertEquals

class SideOfDotTest {

    @Test
    fun `a dot late in the month has its words before it`() {
        assertEquals(SideOfDot(isBeforeDot = true, nearestX = 276f, room = 256f), sideOf(dotX = 300f))
    }

    @Test
    fun `a dot early in the month has its words after it`() {
        assertEquals(SideOfDot(isBeforeDot = false, nearestX = 34f, room = 306f), sideOf(dotX = 10f))
    }

    @Test
    fun `a dot in the middle has its words before it`() {
        assertEquals(SideOfDot(isBeforeDot = true, nearestX = 156f, room = 136f), sideOf(dotX = 180f))
    }

    @Test
    fun `a dot just before the middle has its words after it`() {
        assertEquals(SideOfDot(isBeforeDot = false, nearestX = 203f, room = 137f), sideOf(dotX = 179f))
    }

    private fun sideOf(dotX: Float): SideOfDot = widerSideOfDot(dotX = dotX, chartWidth = 360f, gap = 24f, margin = 20f)
}
