package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.presentation.note.noteAfterClosing

internal fun EditTransactionPage.Editing.following(
    told: EditTransactionIntent.SheetTold,
): EditTransactionPage.Editing = when (told) {
    is EditTransactionIntent.NoteChanged -> typingNote(told.note)
    is EditTransactionIntent.NoteClosed -> closingNote(told.note)
    EditTransactionIntent.SheetDismissed -> copy(sheet = null)
}

private fun EditTransactionPage.Editing.typingNote(text: String): EditTransactionPage.Editing =
    if (sheet == EditTransactionSheet.Note) copy(typedNote = text.takeUnless { it == note }) else this

private fun EditTransactionPage.Editing.closingNote(shownText: String): EditTransactionPage.Editing {
    if (sheet != EditTransactionSheet.Note) return this
    val closedNote: String = noteAfterClosing(note, shownText)
    return copy(
        sheet = null,
        edits = edits.copy(note = closedNote).apartFrom(stored),
        typedNote = null,
        writing = if (closedNote == note) writing else writing.withoutFailure(),
    )
}
