package com.emm.justchill.feature.loan.addpayment

import com.emm.justchill.core.presentation.note.noteAfterClosing

internal fun AddPaymentUiState.typingNote(text: String): AddPaymentUiState =
    if (openSheet == AddPaymentSheet.Note) copy(typedNote = text.takeUnless { it == note }) else this

internal fun AddPaymentUiState.closingNote(shownText: String): AddPaymentUiState {
    if (openSheet != AddPaymentSheet.Note) return this
    return copy(openSheet = null, note = noteAfterClosing(note, shownText), typedNote = null)
}
