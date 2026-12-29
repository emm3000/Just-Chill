package com.emm.justchill.feature.loan.addloan

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.feature.loan.TypedInterest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private const val AMOUNT: String = "amount"
private const val DIRECTION: String = "direction"
private const val DATE: String = "date"
private const val NOTE: String = "note"
private const val TYPED_NOTE: String = "typedNote"
private const val INTEREST: String = "interest"
private const val OTHER_PERSON: String = "otherPerson"
private const val TAKEN_BACK_PERSON: String = "takenBackPerson"
private const val TAKEN_BACK_TIME: String = "takenBackTime"
private const val LOAN_ID: String = "loanId"
private const val SHEET: String = "sheet"
private const val SAVED_DIRECTION: String = "savedDirection"
private const val SAVED_CENTS: String = "savedCents"
private const val SAVED_PERSON: String = "savedPerson"
private const val ALREADY_NOTED: String = "alreadyNoted"

internal fun SavedStateHandle.keepDraftOf(state: AddLoanUiState) {
    set(AMOUNT, state.typed.text)
    set(DIRECTION, state.direction.name)
    set(DATE, state.date?.toString())
    set(NOTE, state.note)
    set(TYPED_NOTE, state.typedNote)
    set(INTEREST, state.interest.text)
    set(OTHER_PERSON, state.otherPersonName)
    set(TAKEN_BACK_PERSON, state.takenBack?.personName)
    set(TAKEN_BACK_TIME, state.takenBack?.time?.toString())
    set(LOAN_ID, state.loanId?.value)
    set(SHEET, state.openSheet?.name)
    set(ALREADY_NOTED, state.attempt is AddLoanAttempt.AlreadyNoted)
    keepSavedLoan((state.attempt as? AddLoanAttempt.Done)?.loan)
}

private fun SavedStateHandle.keepSavedLoan(loan: SavedLoan?) {
    set(SAVED_DIRECTION, loan?.direction?.name)
    set(SAVED_CENTS, loan?.amount?.cents)
    set(SAVED_PERSON, loan?.personName)
}

internal fun AddLoanUiState.withDraftIn(savedState: SavedStateHandle): AddLoanUiState {
    if (AMOUNT !in savedState) return this
    return copy(
        typed = TypedAmount(savedState.get<String>(AMOUNT).orEmpty()),
        direction = savedState.get<String>(DIRECTION)?.let(LoanDirection::valueOf) ?: direction,
        date = savedState.get<String>(DATE)?.let(LocalDate::parse),
        note = savedState.get<String>(NOTE).orEmpty(),
        typedNote = savedState.get<String>(TYPED_NOTE),
        interest = TypedInterest(savedState.get<String>(INTEREST).orEmpty()),
        otherPersonName = savedState.get<String>(OTHER_PERSON).orEmpty(),
        takenBack = savedState.takenBackDebt(),
        loanId = savedState.get<String>(LOAN_ID)?.let(::LoanId),
        openSheet = savedState.get<String>(SHEET)?.let(AddLoanSheet::valueOf),
        attempt = savedState.keptAttempt(),
    )
}

private fun SavedStateHandle.takenBackDebt(): TakenBackPersonAndHour? =
    get<String>(TAKEN_BACK_PERSON)?.let { personName: String ->
        TakenBackPersonAndHour(
            personName = personName,
            time = LocalTime.parse(checkNotNull(get<String>(TAKEN_BACK_TIME))),
        )
    }

private fun SavedStateHandle.keptAttempt(): AddLoanAttempt {
    val saved: SavedLoan? = savedLoan()
    return when {
        saved != null -> AddLoanAttempt.Done(saved)
        get<Boolean>(ALREADY_NOTED) == true -> AddLoanAttempt.AlreadyNoted(canNoteAnother = false)
        else -> AddLoanAttempt.None
    }
}

private fun SavedStateHandle.savedLoan(): SavedLoan? = get<String>(SAVED_DIRECTION)?.let { direction: String ->
    SavedLoan(
        direction = LoanDirection.valueOf(direction),
        amount = Money(checkNotNull(get<Long>(SAVED_CENTS))),
        personName = checkNotNull(get<String>(SAVED_PERSON)),
        undoable = null,
    )
}
