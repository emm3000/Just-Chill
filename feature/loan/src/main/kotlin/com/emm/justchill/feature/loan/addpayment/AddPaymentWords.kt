package com.emm.justchill.feature.loan.addpayment

import androidx.compose.runtime.getValue
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PaymentPart
import com.emm.justchill.core.domain.loan.PersonPayment
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.feature.loan.labels
import com.emm.justchill.feature.loan.shortDay
import kotlinx.datetime.LocalDate

internal fun AddPaymentUiState.title(): String = when (direction) {
    LoanDirection.Lent -> "$personName te pagó"
    LoanDirection.Borrowed -> "Le pagaste a $personName"
}

internal fun SavedPayment.savedWords(): String = when (direction) {
    LoanDirection.Lent -> "Guardaste ${amount.balanceFormatted()} que te pagó $personName"
    LoanDirection.Borrowed -> "Guardaste ${amount.balanceFormatted()} que le pagaste a $personName"
}

internal fun PaymentOutlook.textFor(direction: LoanDirection): String? = when (this) {
    PaymentOutlook.Unknown -> null

    PaymentOutlook.AskAmount -> when (direction) {
        LoanDirection.Lent -> "¿Cuánto te pagó?"
        LoanDirection.Borrowed -> "¿Cuánto le pagaste?"
    }

    PaymentOutlook.NothingLeft -> when (direction) {
        LoanDirection.Lent -> "Ya no te debe nada"
        LoanDirection.Borrowed -> "Ya no le debes nada"
    }

    is PaymentOutlook.AboveBalance -> when (direction) {
        LoanDirection.Lent -> "Es más de lo que te debe: ${balance.balanceFormatted()}"
        LoanDirection.Borrowed -> "Es más de lo que le debes: ${balance.balanceFormatted()}"
    }

    is PaymentOutlook.Leaves -> if (left == Money.Zero) direction.settlesWords() else direction.leavesWords(left)
}

private fun LoanDirection.settlesWords(): String = when (this) {
    LoanDirection.Lent -> "Con esto queda al día"
    LoanDirection.Borrowed -> "Con esto quedas al día"
}

private fun LoanDirection.leavesWords(left: Money): String = when (this) {
    LoanDirection.Lent -> "Le faltarían ${left.balanceFormatted()}"
    LoanDirection.Borrowed -> "Te faltarían ${left.balanceFormatted()}"
}

internal fun PersonPayment.destinationWords(today: LocalDate): List<String> {
    val labels: Map<LoanId, String> = loans.balances.map(LoanBalance::loan).labels(today)
    val shares: List<PaymentPart> = parts
    return shares.map { part: PaymentPart ->
        val destination: String =
            if (part.loan.note.isBlank()) part.loan.dayWords(today) else labels.getValue(part.loan.id)
        if (shares.size == 1) "Va a $destination" else "${part.amount.balanceFormatted()} a $destination"
    }
}

private fun Loan.dayWords(today: LocalDate): String = "la deuda del ${shortDay(lentAt.date, today)}"
