package com.emm.justchill.feature.home

import kotlin.test.Test
import kotlin.test.assertEquals

class TopOfStartLabelTest {

    private val frame: ChartFrame = ChartFrame(
        width = 330f,
        height = 160f,
        topInset = 20f,
        bottomInset = 10f,
        endInset = 20f,
        gapBeforeDot = 21f,
    )

    @Test
    fun `with no limit the words are level with the dot`() {
        assertEquals(80f, topAt(dotY = 100f, limitY = null))
    }

    @Test
    fun `a limit far from the words leaves them level with the dot`() {
        assertEquals(80f, topAt(dotY = 100f, limitY = 78f))
        assertEquals(80f, topAt(dotY = 100f, limitY = 122f))
    }

    @Test
    fun `a low limit that crosses the words sends them above it`() {
        assertEquals(58f, topAt(dotY = 100f, limitY = 100f))
    }

    @Test
    fun `a high limit that crosses the words sends them under it`() {
        assertEquals(77f, topAt(dotY = 90f, limitY = 75f))
    }

    @Test
    fun `the words stay in the chart beside a low dot`() {
        assertEquals(120f, topAt(dotY = 150f, limitY = null))
    }

    private fun topAt(dotY: Float, limitY: Float?): Float =
        topOfStartLabel(dotY = dotY, labelHeight = 40f, limitY = limitY, frame = frame, gap = 2f)
}
