package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.remaining
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral

internal const val LONGEST_NOTE_AS_TITLE: Int = 40

data class LoanSummaryUi(
    val personName: String,
    val principal: String,
    val interestPercentLabel: String,
    val totalDue: String,
    val paidSoFar: String,
    val remaining: String,
    val remainingCents: Long,
    val readableLentAt: String,
    val note: String,
    val direction: LoanDirection,
) {
    val isSettled: Boolean get() = remainingCents == 0L

    val hasNote: Boolean get() = note.isNotBlank()

    val title: String get() = if (isTitledByNote) note.trim() else titleByPerson

    val showsPerson: Boolean get() = isTitledByNote

    val showsNote: Boolean get() = hasNote && !isTitledByNote

    val paymentRequest: String?
        get() = if (remainingCents > 0L && direction == LoanDirection.Lent) {
            paymentRequestMessage(remaining, noteInPaymentRequest)
        } else {
            null
        }

    private val titleByPerson: String
        get() = when (direction) {
            LoanDirection.Lent -> "Préstamo a $personName"
            LoanDirection.Borrowed -> "Préstamo de $personName"
        }

    private val noteInPaymentRequest: String? get() = title.takeIf { isTitledByNote && it.lines().size == 1 }

    private val isTitledByNote: Boolean get() = hasNote && note.trim().length <= LONGEST_NOTE_AS_TITLE
}

fun loanSummaryUi(loan: Loan, paidSoFar: Money): LoanSummaryUi {
    val remainingMoney = remaining(loan.totalDue, paidSoFar)
    return LoanSummaryUi(
        personName = loan.personName,
        principal = formatNeutral(loan.principal.format()),
        interestPercentLabel = "${bpsToPercentText(loan.interestBps)}%",
        totalDue = formatNeutral(loan.totalDue.format()),
        paidSoFar = formatNeutral(paidSoFar.format()),
        remaining = formatNeutral(remainingMoney.format()),
        remainingCents = remainingMoney.cents,
        readableLentAt = SpanishDateFormat.longDate(loan.lentAt.date),
        note = loan.note,
        direction = loan.direction,
    )
}
