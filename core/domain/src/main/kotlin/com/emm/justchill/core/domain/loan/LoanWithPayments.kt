package com.emm.justchill.core.domain.loan

import kotlinx.datetime.LocalDate

data class LoanWithPayments(val balance: LoanBalance, val payments: List<LoanPayment>)

fun List<LoanWithPayments>.balancesByDirection(): List<DirectedPersonBalance> = map { loan: LoanWithPayments ->
    LoanWithLastPayment(balance = loan.balance, lastPaidOn = loan.lastPaidOn)
}.balancesByPersonAndDirection()

val LoanWithPayments.lastPaidOn: LocalDate?
    get() = payments.maxOfOrNull { payment: LoanPayment -> payment.paidAt }?.date
