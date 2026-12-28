package com.emm.justchill.feature.transaction.capture.components

import kotlin.test.Test
import kotlin.test.assertEquals

class PadDetailsFitTest {

    private val drawn: PadDetailsFit = PadDetailsFit(account = 90, day = 80, note = 130, hasDrawings = true)
    private val plain: PadDetailsFit = PadDetailsFit(account = 70, day = 60, note = 110, hasDrawings = false)

    @Test
    fun `the three keep their drawing while they fit to the pixel`() {
        assertEquals(drawn, fit(room = 300))
    }

    @Test
    fun `one pixel less takes the drawing from the three`() {
        assertEquals(plain, fit(room = 299))
    }

    @Test
    fun `without drawings nothing is cut while they fit to the pixel`() {
        assertEquals(plain, fit(room = 240))
    }

    @Test
    fun `one pixel less is taken from the note alone`() {
        assertEquals(plain.copy(note = 109), fit(room = 239))
    }

    @Test
    fun `the note is cut down to the width of its empty name`() {
        assertEquals(plain.copy(note = 50), fit(room = 180))
    }

    @Test
    fun `past that the account is cut`() {
        assertEquals(plain.copy(account = 69, note = 50), fit(room = 179))
    }

    @Test
    fun `the day is never cut`() {
        assertEquals(60, fit(room = 100).day)
    }

    @Test
    fun `an empty note is not stretched to give way`() {
        val withoutNote: PadDetailsFit = plain.copy(note = 50)

        assertEquals(withoutNote.copy(account = 60), fitPadDetails(170, drawn, withoutNote, shortestNote = 50))
    }

    private fun fit(room: Int): PadDetailsFit = fitPadDetails(room, drawn, plain, shortestNote = 50)
}
