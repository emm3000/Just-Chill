package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate

private val largestOpenThenLastSettled: Comparator<DirectedPersonBalance> =
    compareByDescending<DirectedPersonBalance> { balance -> balance.remainingCents }
        .thenByDescending { balance -> balance.lastPaidOn }
        .thenBy { balance -> balance.personName }

private val DirectedPersonBalance.remainingCents: Long
    get() = when (status) {
        is PersonBalanceStatus.Open -> status.remaining.cents
        is PersonBalanceStatus.Settled -> 0L
    }

private val DirectedPersonBalance.lastPaidOn: LocalDate?
    get() = when (status) {
        is PersonBalanceStatus.Open -> null
        is PersonBalanceStatus.Settled -> status.lastPaidOn
    }

fun List<LoanWithLastPayment>.balancesByPersonAndDirection(): List<DirectedPersonBalance> =
    groupBy { it.balance.loan.personKey }
        .flatMap { [personKey: String, loans: List<LoanWithLastPayment>] -> balancesOf(personKey, loans) }
        .sortedWith(largestOpenThenLastSettled)

private fun balancesOf(personKey: String, loans: List<LoanWithLastPayment>): List<DirectedPersonBalance> {
    val personName: String = loans.maxBy { it.balance.loan.lentAt }.balance.loan.personName
    return loans.groupBy { it.balance.loan.direction }
        .map { [direction: LoanDirection, inDirection: List<LoanWithLastPayment>] ->
            DirectedPersonBalance(personKey, personName, direction, inDirection.status())
        }
}

private fun List<LoanWithLastPayment>.status(): PersonBalanceStatus {
    val remaining: Money = fold(Money.Zero) { total: Money, loan: LoanWithLastPayment ->
        total + loan.balance.remaining
    }
    if (remaining.cents <= 0L) return PersonBalanceStatus.Settled(lastPaidOn = mapNotNull { it.lastPaidOn }.maxOrNull())

    val unpaid: List<LoanWithLastPayment> = filter { it.balance.remaining.cents > 0L }
    return PersonBalanceStatus.Open(remaining = remaining, since = unpaid.minOf { it.balance.loan.lentAt }.date)
}
