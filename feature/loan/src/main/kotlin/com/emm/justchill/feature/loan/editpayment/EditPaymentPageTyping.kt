package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.core.presentation.note.noteAfterClosing

internal fun EditPaymentPage.Editing.following(told: EditPaymentIntent.FieldTold): EditPaymentPage.Editing =
    when (told) {
        is EditPaymentIntent.NoteChanged -> typingNote(told.note)
        is EditPaymentIntent.NoteClosed -> closingNote(told.note)
    }

private fun EditPaymentPage.Editing.typingNote(text: String): EditPaymentPage.Editing =
    if (sheet == EditPaymentSheet.Note) copy(typedNote = text.takeUnless { it == note }) else this

private fun EditPaymentPage.Editing.closingNote(shownText: String): EditPaymentPage.Editing {
    if (sheet != EditPaymentSheet.Note) return this
    val closedNote: String = noteAfterClosing(note, shownText)
    val keepsItsWriting: Boolean = closedNote == note || writing.isRunning
    return copy(
        sheet = null,
        edits = edits.copy(note = closedNote).apartFrom(stored),
        typedNote = null,
        writing = if (keepsItsWriting) writing else writing.withoutFailure(),
    )
}
