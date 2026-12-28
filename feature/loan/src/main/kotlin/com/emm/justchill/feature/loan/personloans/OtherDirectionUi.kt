package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.format.titlecaseFirstChar
import com.emm.justchill.feature.loan.dayInSentence
import com.emm.justchill.feature.loan.settledWords
import kotlinx.datetime.LocalDate

data class OtherDirectionUi(val title: String, val dateLine: String?, val remaining: String?)

internal fun DirectedPersonBalance.toOtherDirection(isThisDirectionOpen: Boolean, today: LocalDate): OtherDirectionUi =
    when (val status: PersonBalanceStatus = status) {
        is PersonBalanceStatus.Open -> OtherDirectionUi(
            title = if (isThisDirectionOpen) "También ${direction.owing()}" else direction.owing().titlecaseFirstChar(),
            dateLine = "Desde ${dayInSentence(status.since, today)}",
            remaining = formatNeutral(status.remaining.format()),
        )

        is PersonBalanceStatus.Settled -> OtherDirectionUi(
            title = direction.owed(),
            dateLine = status.lastPaidOn?.let { date -> "${direction.settledWords()} ${dayInSentence(date, today)}" },
            remaining = null,
        )
    }

private fun LoanDirection.owing(): String = when (this) {
    LoanDirection.Lent -> "te debe"
    LoanDirection.Borrowed -> "le debes"
}

private fun LoanDirection.owed(): String = when (this) {
    LoanDirection.Lent -> "Lo que te debía"
    LoanDirection.Borrowed -> "Lo que le debías"
}
