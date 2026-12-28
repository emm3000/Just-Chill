package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.feature.loan.editloan.EditLoanPage
import com.emm.justchill.feature.loan.editpayment.EditPaymentPage
import com.emm.justchill.feature.loan.personloans.borrowed
import com.emm.justchill.feature.loan.personloans.concertTickets
import com.emm.justchill.feature.loan.personloans.december

internal val borrowedAndPaid: LoanWithPayments = borrowed(
    id = "rosa",
    cents = 18_000L,
    on = december(12),
    payments = listOf(5_500L to december(20)),
).let { debt: LoanWithPayments ->
    val loan: Loan = debt.balance.loan.copy(personName = "Rosa Huamán", personKey = "rosa huamán")
    debt.copy(balance = debt.balance.copy(loan = loan))
}

internal fun concertPage(): EditLoanPage.Editing = concertTickets.loanPage()

internal fun fromRosaPage(): EditLoanPage.Editing = borrowedAndPaid.loanPage()

internal fun concertPaymentPage(): EditPaymentPage.Editing = concertTickets.paymentPage()

internal fun toRosaPaymentPage(): EditPaymentPage.Editing = borrowedAndPaid.paymentPage()

private fun LoanWithPayments.loanPage(): EditLoanPage.Editing =
    EditLoanPage.Editing(stored = balance.loan, payments = payments, balances = emptyList())

private fun LoanWithPayments.paymentPage(): EditPaymentPage.Editing =
    EditPaymentPage.Editing(stored = payments.single(), loan = balance.loan, paidByTheOthers = Money.Zero)
