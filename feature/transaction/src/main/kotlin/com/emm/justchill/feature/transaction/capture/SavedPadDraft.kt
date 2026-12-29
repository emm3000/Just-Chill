package com.emm.justchill.feature.transaction.capture

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.amount.TypedAmount
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private const val AMOUNT: String = "amount"
private const val NOTE: String = "note"
private const val TYPED_NOTE: String = "typedNote"
private const val TYPE: String = "type"
private const val DATE: String = "date"
private const val ACCOUNT: String = "account"
private const val PRESELECT_CONSUMED: String = "preselectConsumed"
private const val MOVEMENT_ID: String = "movementId"
private const val SHEET: String = "sheet"
private const val TAKEN_BACK_TIME: String = "takenBackTime"
private const val SAVED_DAY_ONE: String = "savedDayOne"
private const val SAVED_CENTS: String = "savedCents"
private const val SAVED_CATEGORY: String = "savedCategory"
private const val ALREADY_NOTED: String = "alreadyNoted"

internal fun SavedStateHandle.keepDraftOf(state: AddTransactionUiState) {
    set(AMOUNT, state.typed.text)
    set(NOTE, state.note)
    set(TYPED_NOTE, state.typedNote)
    set(TYPE, state.transactionType.name)
    set(DATE, state.date?.toString())
    set(ACCOUNT, state.accountId?.value)
    set(PRESELECT_CONSUMED, state.isPreselectConsumed)
    set(MOVEMENT_ID, state.movementId?.value)
    set(SHEET, state.openSheet?.name)
    set(TAKEN_BACK_TIME, state.takenBackTime?.toString())
    set(ALREADY_NOTED, state.attempt is SaveAttempt.AlreadyNoted)
    keepSavedMovement((state.attempt as? SaveAttempt.Done)?.movement)
}

private fun SavedStateHandle.keepSavedMovement(movement: SavedMovement?) {
    set(SAVED_DAY_ONE, movement?.month?.dates()?.first()?.toString())
    set(SAVED_CENTS, movement?.amount?.cents)
    set(SAVED_CATEGORY, movement?.categoryName)
}

internal fun AddTransactionUiState.withDraftIn(savedState: SavedStateHandle): AddTransactionUiState = copy(
    typed = TypedAmount(savedState.get<String>(AMOUNT).orEmpty()),
    note = savedState.get<String>(NOTE).orEmpty(),
    typedNote = savedState.get<String>(TYPED_NOTE),
    transactionType = savedState.get<String>(TYPE)?.let(TransactionType::valueOf) ?: transactionType,
    date = savedState.get<String>(DATE)?.let(LocalDate::parse),
    accountId = savedState.get<String>(ACCOUNT)?.let(::AccountId),
    isPreselectConsumed = savedState.get<Boolean>(PRESELECT_CONSUMED) ?: false,
    movementId = savedState.get<String>(MOVEMENT_ID)?.let(::TransactionId),
    openSheet = savedState.get<String>(SHEET)?.let(AddTransactionSheet::valueOf),
    takenBackTime = savedState.get<String>(TAKEN_BACK_TIME)?.let(LocalTime::parse),
    attempt = savedState.savedAttempt(),
)

private fun SavedStateHandle.savedAttempt(): SaveAttempt {
    val movement: SavedMovement? = savedMovement()
    return when {
        movement != null -> SaveAttempt.Done(movement)
        get<Boolean>(ALREADY_NOTED) == true -> SaveAttempt.AlreadyNoted(canNoteAnother = false)
        else -> SaveAttempt.None
    }
}

private fun SavedStateHandle.savedMovement(): SavedMovement? = get<String>(SAVED_DAY_ONE)?.let { dayOne: String ->
    SavedMovement(
        month = YearMonth.of(LocalDate.parse(dayOne)),
        amount = Money(checkNotNull(get<Long>(SAVED_CENTS))),
        categoryName = get<String>(SAVED_CATEGORY),
        undoable = null,
    )
}
