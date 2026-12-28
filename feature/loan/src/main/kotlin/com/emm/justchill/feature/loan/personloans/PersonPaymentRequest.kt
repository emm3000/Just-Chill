package com.emm.justchill.feature.loan.personloans

import androidx.compose.runtime.getValue
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.totalDue
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.feature.loan.labels
import kotlinx.datetime.LocalDate

private const val MOST_DEBTS_TOLD: Int = 3

internal fun personPaymentRequest(personName: String, openLoans: List<LoanBalance>, today: LocalDate): String {
    val due: Money = openLoans.sum { balance: LoanBalance -> balance.loan.totalDue }
    val paid: Money = openLoans.sum(LoanBalance::paidSoFar)
    val question: String = "Hola, $personName. ¿Me puedes pagar los ${(due - paid).balanceFormatted()} cuando tengas?"
    val reasons: String? = if (openLoans.size > MOST_DEBTS_TOLD) null else openLoans.reasons(today)
    val explanation: String? = when {
        reasons == null -> if (paid == Money.Zero) null else "Ya me diste ${paid.balanceFormatted()}."
        paid == Money.Zero -> "Son $reasons."
        else -> "Son $reasons, menos los ${paid.balanceFormatted()} que ya me diste."
    }
    return listOfNotNull(question, explanation, "¡Gracias!").joinToString(" ")
}

private fun List<LoanBalance>.sum(amountOf: (LoanBalance) -> Money): Money =
    fold(Money.Zero) { total: Money, balance: LoanBalance -> total + amountOf(balance) }

private fun List<LoanBalance>.reasons(today: LocalDate): String {
    val labels: Map<LoanId, String> = map(LoanBalance::loan).labels(today)
    val reasons: List<String> = sortedBy { balance: LoanBalance -> balance.loan.lentAt }.map { balance: LoanBalance ->
        val loan: Loan = balance.loan
        val label: String = labels.getValue(loan.id)
        val reason: String =
            if (loan.note.isBlank()) "del ${dayOfTheDebt(loan.lentAt.date, today)}" else "de «$label»"
        if (size == 1 && balance.paidSoFar == Money.Zero) reason else "${loan.totalDue.balanceFormatted()} $reason"
    }
    return if (reasons.size == 1) reasons.single() else "${reasons.dropLast(1).joinToString()} y ${reasons.last()}"
}

private fun dayOfTheDebt(date: LocalDate, today: LocalDate): String = if (date.year == today.year) {
    "${date.day} de ${SpanishDateFormat.fullMonth(date.month)}"
} else {
    SpanishDateFormat.longDate(date)
}
