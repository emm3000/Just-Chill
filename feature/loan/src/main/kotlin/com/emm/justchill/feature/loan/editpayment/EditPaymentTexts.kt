package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.feature.loan.editor.message
import com.emm.justchill.feature.loan.firstName
import com.emm.justchill.feature.loan.nameInSentence
import kotlinx.datetime.LocalDate

internal fun Loan.paymentTitle(): String = when (direction) {
    LoanDirection.Lent -> "${firstName(personName)} te pagó"
    LoanDirection.Borrowed -> "Le pagaste a ${firstName(personName)}"
}

internal fun EditPaymentPage.Editing.footMessage(today: LocalDate): String? =
    if (isTooMuch) tooMuchWords(today) else writing.failure?.message(record = "el pago")

private fun EditPaymentPage.Editing.tooMuchWords(today: LocalDate): String =
    "En ${loan.nameInSentence(today)} caben ${mostThatFits.balanceFormatted()}. Lo demás, anótalo como otro pago"

internal fun DeletedPayment.notice(today: LocalDate): String =
    "Borraste el pago de ${payment.amount.balanceFormatted()} de ${loan.nameInSentence(today)}"
