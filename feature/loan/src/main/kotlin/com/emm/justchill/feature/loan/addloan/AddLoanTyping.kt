package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.core.presentation.note.noteAfterClosing
import com.emm.justchill.feature.loan.TypedInterest

internal fun AddLoanUiState.naming(name: String): AddLoanUiState =
    if (openSheet != AddLoanSheet.OtherPerson || name == otherPersonName) {
        this
    } else {
        withoutRefusal().copy(otherPersonName = name)
    }

internal fun AddLoanUiState.charging(change: TypedInterest.() -> TypedInterest): AddLoanUiState =
    if (openSheet == AddLoanSheet.Interest) copy(interest = interest.change()) else this

internal fun AddLoanUiState.closingTheInterest(shownText: String): AddLoanUiState =
    if (openSheet == AddLoanSheet.Interest) {
        copy(openSheet = null, interest = interest.closedWith(shownText))
    } else {
        this
    }

internal fun AddLoanUiState.typingNote(text: String): AddLoanUiState =
    if (openSheet == AddLoanSheet.Note) copy(typedNote = text.takeUnless { it == note }) else this

internal fun AddLoanUiState.closingNote(shownText: String): AddLoanUiState {
    if (openSheet != AddLoanSheet.Note) return this
    return copy(openSheet = null, note = noteAfterClosing(note, shownText), typedNote = null)
}

private fun AddLoanUiState.withoutRefusal(): AddLoanUiState = when (attempt) {
    AddLoanAttempt.Failed, AddLoanAttempt.NamedTheReader, is AddLoanAttempt.AlreadyNoted ->
        copy(attempt = AddLoanAttempt.None)

    AddLoanAttempt.None, AddLoanAttempt.AmountMissing, AddLoanAttempt.Running, is AddLoanAttempt.Done -> this
}
