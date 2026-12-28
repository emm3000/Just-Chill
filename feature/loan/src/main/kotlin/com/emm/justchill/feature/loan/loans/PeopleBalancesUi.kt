package com.emm.justchill.feature.loan.loans

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import kotlinx.datetime.LocalDate

data class PeopleBalancesUi(val lent: OpenBalancesUi?, val borrowed: OpenBalancesUi?, val settled: List<PersonRowUi>)

fun List<DirectedPersonBalance>.toUi(today: LocalDate): PeopleBalancesUi = PeopleBalancesUi(
    lent = openBalances(LoanDirection.Lent, today),
    borrowed = openBalances(LoanDirection.Borrowed, today),
    settled = settledPeople(today),
)

private fun List<DirectedPersonBalance>.openBalances(direction: LoanDirection, today: LocalDate): OpenBalancesUi? {
    val inDirection: List<DirectedPersonBalance> = filter { it.direction == direction }
    val open: List<PersonBalanceStatus.Open> = inDirection.mapNotNull { it.status as? PersonBalanceStatus.Open }
    if (open.isEmpty()) return null

    val total: Money = open.fold(Money.Zero) { sum: Money, status: PersonBalanceStatus.Open -> sum + status.remaining }
    return OpenBalancesUi(
        total = formatNeutral(total.format()),
        people = inDirection.filter { it.status is PersonBalanceStatus.Open }.map { it.toRow(today) },
    )
}

private fun List<DirectedPersonBalance>.settledPeople(today: LocalDate): List<PersonRowUi> =
    groupBy { it.personKey }.values
        .filter { ofPerson -> ofPerson.all { it.status is PersonBalanceStatus.Settled } }
        .map { ofPerson -> ofPerson.settledLast().toRow(today) }

private fun List<DirectedPersonBalance>.settledLast(): DirectedPersonBalance = maxWith(
    compareBy({ (it.status as? PersonBalanceStatus.Settled)?.lastPaidOn }, { it.direction == LoanDirection.Lent }),
)
