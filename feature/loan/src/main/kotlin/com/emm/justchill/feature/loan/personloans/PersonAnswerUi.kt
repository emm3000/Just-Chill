package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.domain.loan.lastPaidOn
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.format.titlecaseFirstChar
import com.emm.justchill.feature.loan.dayInSentence
import kotlinx.datetime.LocalDate

sealed interface PersonAnswerUi {

    data class Open(val remaining: String, val progress: String) : PersonAnswerUi

    data class Settled(val summary: String?) : PersonAnswerUi

    data object NothingNoted : PersonAnswerUi
}

internal fun personAnswer(
    status: PersonBalanceStatus?,
    loans: List<LoanWithPayments>,
    direction: LoanDirection,
    today: LocalDate,
): PersonAnswerUi = when (status) {
    null -> PersonAnswerUi.NothingNoted

    is PersonBalanceStatus.Open -> PersonAnswerUi.Open(
        remaining = formatNeutral(status.remaining.format()),
        progress = loans.progress(status, direction, today),
    )

    is PersonBalanceStatus.Settled -> PersonAnswerUi.Settled(
        summary = status.lastPaidOn?.let { date: LocalDate ->
            val total: String = formatNeutral(loans.totalDue().format())
            "${dayInSentence(date, today).titlecaseFirstChar()}. Fueron $total en total."
        },
    )
}

private fun List<LoanWithPayments>.progress(
    status: PersonBalanceStatus.Open,
    direction: LoanDirection,
    today: LocalDate,
): String {
    val due: Money = filter { loan -> loan.countsSince(status.since) }.totalDue()
    val paid: Money = due - status.remaining
    if (paid.cents <= 0L) return "Desde ${dayInSentence(status.since, today)}"

    val given: String = when (direction) {
        LoanDirection.Lent -> "Ya te dio"
        LoanDirection.Borrowed -> "Ya le diste"
    }
    return "$given ${formatNeutral(paid.format())} de ${formatNeutral(due.format())}"
}

private fun LoanWithPayments.countsSince(since: LocalDate): Boolean {
    val settledOn: LocalDate? = lastPaidOn
    return balance.remaining.cents > 0L || (settledOn != null && settledOn > since)
}

private fun List<LoanWithPayments>.totalDue(): Money =
    fold(Money.Zero) { total: Money, loan: LoanWithPayments -> total + loan.balance.loan.totalDue }
