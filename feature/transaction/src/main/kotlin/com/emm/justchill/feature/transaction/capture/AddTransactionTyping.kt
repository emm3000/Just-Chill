package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.presentation.note.noteAfterClosing

internal fun AddTransactionUiState.typingNote(text: String): AddTransactionUiState =
    if (openSheet == AddTransactionSheet.Note) copy(typedNote = text.takeUnless { it == note }) else this

internal fun AddTransactionUiState.closingNote(shownText: String): AddTransactionUiState {
    if (openSheet != AddTransactionSheet.Note) return this
    return copy(openSheet = null, note = noteAfterClosing(note, shownText), typedNote = null)
}
