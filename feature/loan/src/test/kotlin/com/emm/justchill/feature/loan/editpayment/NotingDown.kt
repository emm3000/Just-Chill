package com.emm.justchill.feature.loan.editpayment

internal fun notingDown(note: String): List<EditPaymentIntent> =
    listOf(EditPaymentIntent.SheetRequested(EditPaymentSheet.Note), EditPaymentIntent.NoteClosed(note))

internal fun EditPaymentViewModel.note(text: String) {
    notingDown(text).forEach(::onIntent)
}
