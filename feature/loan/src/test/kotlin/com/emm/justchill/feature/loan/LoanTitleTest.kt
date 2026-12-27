package com.emm.justchill.feature.loan

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LoanTitleTest {

    private val noteAtTheLimit: String = "a".repeat(LONGEST_NOTE_AS_TITLE)
    private val noteOverTheLimit: String = "a".repeat(LONGEST_NOTE_AS_TITLE + 1)

    @Test
    fun `a short note titles the loan and leaves the person to a property`() {
        val summary: LoanSummaryUi = loanSummary(note = " Para el carro ")

        assertEquals("Para el carro", summary.title)
        assertTrue(summary.showsPerson)
        assertFalse(summary.showsNote)
    }

    @Test
    fun `without a note the person titles the loan and no property repeats it`() {
        val summary: LoanSummaryUi = loanSummary(note = "  ")

        assertEquals("Préstamo a María", summary.title)
        assertFalse(summary.showsPerson)
        assertFalse(summary.showsNote)
    }

    @Test
    fun `a note over the limit stays whole in its property`() {
        val summary: LoanSummaryUi = loanSummary(note = noteOverTheLimit)

        assertEquals("Préstamo a María", summary.title)
        assertTrue(summary.showsNote)
        assertFalse(summary.showsPerson)
    }

    @Test
    fun `a note exactly at the limit is still a title`() {
        assertEquals(noteAtTheLimit, loanSummary(note = noteAtTheLimit).title)
    }
}
