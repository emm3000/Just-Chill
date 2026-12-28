package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LoanTitleTest {

    private val noteAtTheLimit: String = "a".repeat(LONGEST_NOTE_AS_TITLE)
    private val noteOverTheLimit: String = "a".repeat(LONGEST_NOTE_AS_TITLE + 1)

    @Test
    fun `a short note titles the loan`() {
        assertEquals("Para el carro", loanSummary(note = " Para el carro ").title)
    }

    @Test
    fun `a loan titled by its note names the person in a property`() {
        assertTrue(loanSummary(note = "Para el carro").showsPerson)
    }

    @Test
    fun `a note in the title is not repeated in a property`() {
        assertFalse(loanSummary(note = "Para el carro").showsNote)
    }

    @Test
    fun `without a note the person titles the loan`() {
        assertEquals("Préstamo a María", loanSummary(note = "  ").title)
    }

    @Test
    fun `a person in the title is not repeated in a property`() {
        assertFalse(loanSummary(note = "  ").showsPerson)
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

    @Test
    fun `money borrowed is titled as the person's loan`() {
        assertEquals("Préstamo de María", loanSummary(direction = LoanDirection.Borrowed).title)
    }

    @Test
    fun `money borrowed has nobody to ask`() {
        assertNotNull(loanSummary(direction = LoanDirection.Lent).paymentRequest)
        assertNull(loanSummary(direction = LoanDirection.Borrowed).paymentRequest)
    }
}
