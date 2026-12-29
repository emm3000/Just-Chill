package com.emm.justchill.feature.loan.addloan

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.feature.loan.TypedInterest
import com.emm.justchill.feature.loan.keepDraft
import com.emm.justchill.feature.loan.readableDraftOrNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

@Serializable
internal data class SavedLoanDraft(
    val amount: String = "",
    val direction: LoanDirection = LoanDirection.Lent,
    val date: LocalDate? = null,
    val note: String = "",
    val typedNote: String? = null,
    val interest: String = "",
    val otherPerson: String = "",
    val takenBackPerson: String? = null,
    val takenBackTime: LocalTime? = null,
    val loanId: String? = null,
    val sheet: AddLoanSheet? = null,
    val savedDirection: LoanDirection? = null,
    val savedCents: Long? = null,
    val savedPerson: String? = null,
    val isAlreadyNoted: Boolean = false,
)

internal fun SavedStateHandle.keepDraftOf(state: AddLoanUiState) {
    val saved: SavedLoan? = (state.attempt as? AddLoanAttempt.Done)?.loan
    keepDraft(
        SavedLoanDraft(
            amount = state.typed.text,
            direction = state.direction,
            date = state.date,
            note = state.note,
            typedNote = state.typedNote,
            interest = state.interest.text,
            otherPerson = state.otherPersonName,
            takenBackPerson = state.takenBack?.personName,
            takenBackTime = state.takenBack?.time,
            loanId = state.loanId?.value,
            sheet = state.openSheet,
            savedDirection = saved?.direction,
            savedCents = saved?.amount?.cents,
            savedPerson = saved?.personName,
            isAlreadyNoted = state.attempt is AddLoanAttempt.AlreadyNoted,
        ),
    )
}

internal fun AddLoanUiState.withDraftIn(savedState: SavedStateHandle): AddLoanUiState {
    val draft: SavedLoanDraft = savedState.readableDraftOrNull() ?: return this
    return copy(
        typed = TypedAmount(draft.amount),
        direction = draft.direction,
        date = draft.date,
        note = draft.note,
        typedNote = draft.typedNote,
        interest = TypedInterest(draft.interest),
        otherPersonName = draft.otherPerson,
        takenBack = draft.takenBackDebt(),
        loanId = draft.loanId?.let(::LoanId),
        openSheet = draft.sheet,
        attempt = draft.keptAttempt(),
    )
}

private fun SavedLoanDraft.takenBackDebt(): TakenBackPersonAndHour? {
    if (takenBackPerson == null || takenBackTime == null) return null
    return TakenBackPersonAndHour(personName = takenBackPerson, time = takenBackTime)
}

private fun SavedLoanDraft.keptAttempt(): AddLoanAttempt {
    val saved: SavedLoan? = savedLoan()
    return when {
        saved != null -> AddLoanAttempt.Done(saved)
        isAlreadyNoted -> AddLoanAttempt.AlreadyNoted(canNoteAnother = false)
        else -> AddLoanAttempt.None
    }
}

private fun SavedLoanDraft.savedLoan(): SavedLoan? {
    if (savedDirection == null || savedCents == null || savedPerson == null) return null
    return SavedLoan(savedDirection, Money(savedCents), savedPerson, undoable = null)
}
