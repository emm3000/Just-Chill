package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatExpense
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.feature.loan.labels
import com.emm.justchill.feature.loan.noteOnOneLine
import com.emm.justchill.feature.loan.shortDay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

private data class DatedEvent(val at: LocalDateTime, val isPayment: Boolean, val event: LoanEventUi)

private val latestFirst: Comparator<DatedEvent> = compareByDescending<DatedEvent> { it.at }
    .thenByDescending { it.isPayment }
    .thenBy { it.event.key }

internal fun List<LoanWithPayments>.toEvents(today: LocalDate): List<LoanEventUi> {
    val labels: Map<LoanId, String> = if (size > 1) map { it.balance.loan }.labels(today) else emptyMap()
    return flatMap { it.datedEvents(labels[it.balance.loan.id], today) }
        .sortedWith(latestFirst)
        .map { it.event }
}

private fun LoanWithPayments.datedEvents(label: String?, today: LocalDate): List<DatedEvent> {
    val loan: Loan = balance.loan
    val lending = DatedEvent(at = loan.lentAt, isPayment = false, event = loan.toEvent(today))
    return payments.map { payment: LoanPayment ->
        DatedEvent(at = payment.paidAt, isPayment = true, event = payment.toEvent(loan.direction, label, today))
    } + lending
}

private fun Loan.toEvent(today: LocalDate): LoanEventUi {
    val amount: String = formatNeutral(totalDue.format())
    val lendingWords: String = when (direction) {
        LoanDirection.Lent -> "Le prestaste"
        LoanDirection.Borrowed -> "Te prestó"
    }
    val note: String = noteOnOneLine()
    val day: String = shortDay(lentAt.date, today)
    return LoanEventUi(
        key = "loan-${id.value}",
        record = LoanRecord.Debt(id),
        title = note.ifEmpty { lendingWords },
        secondLine = if (totalDue == principal) day else "$day · con interés",
        amount = amount,
        spokenAmount = if (note.isEmpty()) amount else "${lendingWords.lowercase()} $amount",
        isMoneyReceived = direction == LoanDirection.Borrowed,
    )
}

private fun LoanPayment.toEvent(direction: LoanDirection, loanLabel: String?, today: LocalDate): LoanEventUi {
    val day: String = shortDay(paidAt.date, today)
    return LoanEventUi(
        key = "payment-${id.value}",
        record = LoanRecord.Payment(id),
        title = when (direction) {
            LoanDirection.Lent -> "Te pagó"
            LoanDirection.Borrowed -> "Le pagaste"
        },
        secondLine = if (loanLabel == null) day else "$loanLabel · $day",
        amount = formatExpense(amount.format()),
        spokenAmount = formatNeutral(amount.format()),
        isMoneyReceived = direction == LoanDirection.Lent,
    )
}
