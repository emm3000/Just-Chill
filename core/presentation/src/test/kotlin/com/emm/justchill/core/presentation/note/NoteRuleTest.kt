package com.emm.justchill.core.presentation.note

import kotlin.test.Test
import kotlin.test.assertEquals

class NoteRuleTest {

    private val full: String = "a".repeat(120)
    private val tooLong: String = "a".repeat(200)

    @Test
    fun `a note takes up to 120 characters`() {
        assertEquals(listOf(true, false), listOf(full, full + "b").map { to: String -> canChangeNote("Taxi", to) })
    }

    @Test
    fun `a note over the limit can only get shorter`() {
        val changes: List<String> = listOf("a".repeat(199), "a".repeat(200), "a".repeat(201))

        assertEquals(listOf(true, true, false), changes.map { to: String -> canChangeNote(tooLong, to) })
    }

    @Test
    fun `a note is kept without the spaces at its ends`() {
        assertEquals("Menú con Ana", noteAfterClosing(note = "Taxi", shownText = "  Menú con Ana "))
    }

    @Test
    fun `a note of spaces is no note`() {
        assertEquals("", noteAfterClosing(note = "Taxi", shownText = "   "))
    }

    @Test
    fun `a note that does not fit leaves the one there was`() {
        assertEquals("Taxi", noteAfterClosing(note = "Taxi", shownText = full + "b"))
    }

    @Test
    fun `a note over the limit is kept once it is shorter`() {
        assertEquals("a".repeat(150), noteAfterClosing(note = tooLong, shownText = "a".repeat(150)))
    }

    @Test
    fun `an untouched note keeps the spaces it was stored with`() {
        assertEquals(" Taxi ", noteAfterClosing(note = " Taxi ", shownText = " Taxi "))
    }
}
