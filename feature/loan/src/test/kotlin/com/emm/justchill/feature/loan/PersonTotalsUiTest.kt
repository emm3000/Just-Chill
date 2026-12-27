package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.loan.PersonRemainingTone
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PersonTotalsUiTest {

    private val openLoan: LoanBalance = balance(id = "open", principal = 20_000L, totalDue = 21_000L, paid = 5_000L)
    private val settledLoan: LoanBalance =
        balance(id = "settled", principal = 10_000L, totalDue = 10_000L, paid = 10_000L)

    @Test
    fun `the totals add every loan of the person`() {
        val totals: PersonTotalsUi? = listOf(openLoan, settledLoan).personTotals()

        assertEquals("+S/\u00A0160.00", totals?.balance?.remaining)
        assertEquals("S/\u00A0300.00", totals?.principal)
        assertEquals("S/\u00A0150.00", totals?.paidSoFar)
    }

    @Test
    fun `a person who owes takes the positive tone`() {
        assertEquals(PersonRemainingTone.Positive, listOf(openLoan).personTotals()?.balance?.tone)
    }

    @Test
    fun `a person with every loan paid is settled`() {
        assertEquals(true, listOf(settledLoan).personTotals()?.balance?.isSettled)
    }

    @Test
    fun `a settled person takes the muted tone`() {
        assertEquals(PersonRemainingTone.Muted, listOf(settledLoan).personTotals()?.balance?.tone)
    }

    @Test
    fun `with interest the total to pay minus what was paid is what the person owes`() {
        val totals: PersonTotalsUi? = listOf(openLoan, settledLoan).personTotals()

        assertEquals("S/\u00A0310.00", totals?.totalDueWithInterest)
        assertEquals("S/\u00A0150.00", totals?.paidSoFar)
        assertEquals("+S/\u00A0160.00", totals?.balance?.remaining)
    }

    @Test
    fun `without interest there is no total to pay beside what was lent`() {
        assertNull(listOf(settledLoan).personTotals()?.totalDueWithInterest)
    }

    @Test
    fun `a person without loans has no totals`() {
        assertNull(emptyList<LoanBalance>().personTotals())
    }

    private fun balance(id: String, principal: Long, totalDue: Long, paid: Long): LoanBalance = LoanBalance(
        loan = Loan(
            id = LoanId(id),
            personName = "Ana",
            personKey = "ana",
            principal = Money(principal),
            interestBps = 0,
            totalDue = Money(totalDue),
            note = "",
            lentAt = LocalDateTime.parse("2026-08-10T12:00:00"),
        ),
        paidSoFar = Money(paid),
    )
}
