package com.emm.justchill.feature.loan.editloan

internal fun notingDown(note: String): List<EditLoanIntent> =
    listOf(EditLoanIntent.SheetRequested(EditLoanSheet.Note), EditLoanIntent.NoteClosed(note))

internal fun EditLoanViewModel.note(text: String) {
    notingDown(text).forEach(::onIntent)
}
