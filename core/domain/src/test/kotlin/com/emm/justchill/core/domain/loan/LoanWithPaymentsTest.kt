package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.atTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LoanWithPaymentsTest {

    private val decemberFirst: LocalDate = LocalDate(2026, Month.DECEMBER, 1)
    private val decemberTenth: LocalDate = LocalDate(2026, Month.DECEMBER, 10)
    private val decemberTwentieth: LocalDate = LocalDate(2026, Month.DECEMBER, 20)
    private val noon: LocalTime = LocalTime(hour = 12, minute = 0)

    @Test
    fun `the last payment is the latest whatever the order`() {
        assertEquals(decemberTwentieth, loan(decemberTwentieth, decemberTenth).lastPaidOn)
    }

    @Test
    fun `a loan nobody paid has no last payment`() {
        assertNull(loan().lastPaidOn)
    }

    @Test
    fun `a direction is settled on the day of its last payment`() {
        assertEquals(
            listOf<PersonBalanceStatus>(PersonBalanceStatus.Settled(decemberTwentieth)),
            listOf(loan(decemberTenth, decemberTwentieth)).balancesByDirection().map { it.status },
        )
    }

    private fun loan(vararg paidOn: LocalDate): LoanWithPayments = LoanWithPayments(
        balance = LoanBalance(
            loan = Loan(
                id = LoanId("loan"),
                personName = "Ana",
                personKey = "ana",
                principal = Money(100L * paidOn.size),
                interestBps = 0,
                totalDue = Money(100L * paidOn.size),
                note = "",
                lentAt = decemberFirst.atTime(noon),
            ),
            paidSoFar = Money(100L * paidOn.size),
        ),
        payments = paidOn.map { day: LocalDate ->
            LoanPayment(
                id = LoanPaymentId("payment-$day"),
                loanId = LoanId("loan"),
                amount = Money(100L),
                method = PaymentMethod.Cash,
                paidAt = day.atTime(noon),
                note = "",
            )
        },
    )
}
