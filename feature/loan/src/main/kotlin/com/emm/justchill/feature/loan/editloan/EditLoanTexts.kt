package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.feature.loan.editor.message
import com.emm.justchill.feature.loan.firstName
import com.emm.justchill.feature.loan.nameInSentence
import kotlinx.datetime.LocalDate

internal val LoanDirection.personLabel: String
    get() = when (this) {
        LoanDirection.Lent -> "A quién"
        LoanDirection.Borrowed -> "Quién te prestó"
    }

internal fun EditLoanPage.Editing.footMessage(): String? =
    if (isBelowPaid) belowPaidWords() else writing.failure?.message(record = "la deuda")

internal fun EditLoanPage.Editing.paidGoesAlong(): String? =
    if (paid == Money.Zero) null else "Los ${paid.balanceFormatted()} ya pagados se van con la deuda."

private fun EditLoanPage.Editing.belowPaidWords(): String {
    val whoPaidOrLent: String = firstName(stored.personName)
    val alreadyPaid: String = when (stored.direction) {
        LoanDirection.Lent -> "$whoPaidOrLent ya te dio ${paid.balanceFormatted()}."
        LoanDirection.Borrowed -> "Ya le diste ${paid.balanceFormatted()} a $whoPaidOrLent."
    }
    return "$alreadyPaid La deuda no puede ser menor"
}

internal fun DeletedLoan.notice(today: LocalDate): String {
    val debt: String = "Borraste ${loan.nameInSentence(today)}, ${loan.principal.balanceFormatted()}"
    return when (paymentCount) {
        0 -> debt
        1 -> "$debt, y su pago"
        else -> "$debt, y sus $paymentCount pagos"
    }
}
