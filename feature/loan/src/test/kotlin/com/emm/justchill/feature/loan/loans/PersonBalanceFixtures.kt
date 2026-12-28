package com.emm.justchill.feature.loan.loans

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

val today: LocalDate = LocalDate(2026, Month.DECEMBER, 28)
val novemberDay: LocalDate = LocalDate(2026, Month.NOVEMBER, 22)
val decemberDay: LocalDate = LocalDate(2026, Month.DECEMBER, 20)

val lentToAna: DirectedPersonBalance = open("Ana Torres", LoanDirection.Lent, cents = 24_500L)
val lentToLuis: DirectedPersonBalance = open("Luis", LoanDirection.Lent, cents = 12_000L)
val borrowedFromRosa: DirectedPersonBalance = open("Rosa", LoanDirection.Borrowed, cents = 8_000L)
val settledByJuan: DirectedPersonBalance = settled("Juan", LoanDirection.Lent, lastPaidOn = decemberDay)

fun open(
    personName: String,
    direction: LoanDirection,
    cents: Long,
    since: LocalDate = novemberDay,
): DirectedPersonBalance = DirectedPersonBalance(
    personKey = personKey(personName),
    personName = personName,
    direction = direction,
    status = PersonBalanceStatus.Open(remaining = Money(cents), since = since),
)

fun settled(personName: String, direction: LoanDirection, lastPaidOn: LocalDate?): DirectedPersonBalance =
    DirectedPersonBalance(
        personKey = personKey(personName),
        personName = personName,
        direction = direction,
        status = PersonBalanceStatus.Settled(lastPaidOn),
    )
