package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.presentation.note.noteAfterClosing
import com.emm.justchill.feature.loan.TypedInterest

internal fun EditLoanPage.Editing.following(told: EditLoanIntent.FieldTold): EditLoanPage.Editing = when (told) {
    is EditLoanIntent.OtherPersonNameChanged -> typing(told.name)

    is EditLoanIntent.InterestChanged -> charging { typed(told.percentText) }

    is EditLoanIntent.InterestRefused -> charging { refusing(told.percentText) }

    is EditLoanIntent.InterestClosed ->
        if (sheet == EditLoanSheet.Interest) charging { closedWith(told.percentText) }.withoutSheet() else this

    is EditLoanIntent.NoteChanged -> typingNote(told.note)

    is EditLoanIntent.NoteClosed -> closingNote(told.note)
}

internal fun EditLoanPage.Editing.typing(name: String): EditLoanPage.Editing =
    if (sheet != EditLoanSheet.OtherPerson || name == otherPersonName) {
        this
    } else {
        copy(otherPersonName = name, readerRefusals = 0)
    }

private fun EditLoanPage.Editing.charging(change: TypedInterest.() -> TypedInterest): EditLoanPage.Editing {
    val changed: TypedInterest = interest.change()
    return if (sheet != EditLoanSheet.Interest || changed == interest) {
        this
    } else {
        copy(
            edits = edits.copy(interest = changed),
            writing = if (writing.isRunning) writing else writing.withoutFailure(),
        )
    }
}

private fun EditLoanPage.Editing.typingNote(text: String): EditLoanPage.Editing =
    if (sheet == EditLoanSheet.Note) copy(typedNote = text.takeUnless { it == note }) else this

private fun EditLoanPage.Editing.closingNote(shownText: String): EditLoanPage.Editing {
    if (sheet != EditLoanSheet.Note) return this
    val closedNote: String = noteAfterClosing(note, shownText)
    val keepsItsWriting: Boolean = closedNote == note || writing.isRunning
    return copy(
        sheet = null,
        edits = edits.copy(note = closedNote).apartFrom(stored),
        typedNote = null,
        writing = if (keepsItsWriting) writing else writing.withoutFailure(),
    )
}
