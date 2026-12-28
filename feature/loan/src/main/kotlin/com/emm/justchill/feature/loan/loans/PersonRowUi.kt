package com.emm.justchill.feature.loan.loans

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import kotlinx.datetime.LocalDate

data class PersonRowUi(
    val personKey: String,
    val personName: String,
    val direction: LoanDirection,
    val dateLine: String?,
    val remaining: String?,
) {

    val canOpen: Boolean get() = direction == LoanDirection.Lent
}

internal fun DirectedPersonBalance.toRow(today: LocalDate): PersonRowUi =
    when (val status: PersonBalanceStatus = status) {
        is PersonBalanceStatus.Open -> row(
            dateLine = "Desde ${dayInSentence(status.since, today)}",
            remaining = formatNeutral(status.remaining.format()),
        )

        is PersonBalanceStatus.Settled -> row(
            dateLine = status.lastPaidOn?.let { date -> "${settledWords()} ${dayInSentence(date, today)}" },
            remaining = null,
        )
    }

private fun DirectedPersonBalance.row(dateLine: String?, remaining: String?): PersonRowUi = PersonRowUi(
    personKey = personKey,
    personName = personName,
    direction = direction,
    dateLine = dateLine,
    remaining = remaining,
)

private fun DirectedPersonBalance.settledWords(): String = when (direction) {
    LoanDirection.Lent -> "Terminó de pagarte"
    LoanDirection.Borrowed -> "Terminaste de pagarle"
}
