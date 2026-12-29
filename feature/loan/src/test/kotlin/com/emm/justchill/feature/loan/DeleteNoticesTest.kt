package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.feature.loan.editloan.DeletedLoan
import com.emm.justchill.feature.loan.editloan.notice
import com.emm.justchill.feature.loan.editpayment.DeletedPayment
import com.emm.justchill.feature.loan.editpayment.notice
import com.emm.justchill.feature.loan.personloans.concertTickets
import kotlin.test.Test
import kotlin.test.assertEquals

class DeleteNoticesTest {

    private val undo: Undo = Undo {}
    private val concert: Loan = concertTickets.balance.loan
    private val withoutNote: Loan = borrowedAndPaid.balance.loan

    @Test
    fun `the notice of a debt counts the payments that went with it`() {
        val notices: List<String> = listOf(0, 1, 2).map { DeletedLoan(concert, it, undo).notice(today) }

        assertEquals(
            listOf(
                "Borraste Entradas al concierto, S/\u00A0180.00",
                "Borraste Entradas al concierto, S/\u00A0180.00, y su pago",
                "Borraste Entradas al concierto, S/\u00A0180.00, y sus 2 pagos",
            ),
            notices,
        )
    }

    @Test
    fun `the notice of a debt with interest says the figure of its row`() {
        val withInterest: Loan =
            concert.copy(principal = Money(20_000L), interestBps = 750, totalDue = Money(21_500L))

        assertEquals(
            "Borraste Entradas al concierto, S/\u00A0215.00",
            DeletedLoan(withInterest, paymentCount = 0, undo).notice(today),
        )
    }

    @Test
    fun `the notice of a payment names its debt`() {
        val payment: LoanPayment = concertTickets.payments.single()

        assertEquals(
            listOf(
                "Borraste el pago de S/\u00A055.00 de Entradas al concierto",
                "Borraste el pago de S/\u00A055.00 de la deuda del 12 dic",
            ),
            listOf(concert, withoutNote).map { DeletedPayment(payment, it, undo).notice(today) },
        )
    }

    @Test
    fun `a debt without a note is named by its day`() {
        assertEquals(
            "Borraste la deuda del 12 dic, S/\u00A0180.00",
            DeletedLoan(withoutNote, paymentCount = 0, undo).notice(today),
        )
    }
}
