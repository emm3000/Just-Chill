package com.emm.justchill.feature.loan.addpayment

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.TypedAmount
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private const val AMOUNT: String = "amount"
private const val METHOD: String = "method"
private const val DATE: String = "date"
private const val NOTE: String = "note"
private const val TYPED_NOTE: String = "typedNote"
private const val TAKEN_BACK_TIME: String = "takenBackTime"
private const val PAYMENT_ID: String = "paymentId"
private const val SHEET: String = "sheet"
private const val SAVED_CENTS: String = "savedCents"
private const val ALREADY_NOTED: String = "alreadyNoted"

internal fun SavedStateHandle.keepDraftOf(state: AddPaymentUiState) {
    set(AMOUNT, state.typed.text)
    set(METHOD, state.method.name)
    set(DATE, state.date?.toString())
    set(NOTE, state.note)
    set(TYPED_NOTE, state.typedNote)
    set(TAKEN_BACK_TIME, state.takenBackTime?.toString())
    set(PAYMENT_ID, state.paymentId?.value)
    set(SHEET, state.openSheet?.name)
    set(SAVED_CENTS, (state.attempt as? AddPaymentAttempt.Done)?.payment?.amount?.cents)
    set(ALREADY_NOTED, state.attempt is AddPaymentAttempt.AlreadyNoted)
}

internal fun AddPaymentUiState.withDraftIn(savedState: SavedStateHandle): AddPaymentUiState {
    if (AMOUNT !in savedState) return this
    return copy(
        typed = TypedAmount(savedState.get<String>(AMOUNT).orEmpty()),
        method = savedState.get<String>(METHOD)?.let(PaymentMethod::valueOf) ?: method,
        date = savedState.get<String>(DATE)?.let(LocalDate::parse),
        note = savedState.get<String>(NOTE).orEmpty(),
        typedNote = savedState.get<String>(TYPED_NOTE),
        takenBackTime = savedState.get<String>(TAKEN_BACK_TIME)?.let(LocalTime::parse),
        paymentId = savedState.get<String>(PAYMENT_ID)?.let(::LoanPaymentId),
        openSheet = savedState.get<String>(SHEET)?.let(AddPaymentSheet::valueOf),
        attempt = attemptIn(savedState),
    )
}

private fun AddPaymentUiState.attemptIn(savedState: SavedStateHandle): AddPaymentAttempt {
    val savedCents: Long? = savedState.get<Long>(SAVED_CENTS)
    return when {
        savedCents != null -> savedBefore(savedCents)
        savedState.get<Boolean>(ALREADY_NOTED) == true -> AddPaymentAttempt.AlreadyNoted(canNoteAnother = false)
        else -> AddPaymentAttempt.None
    }
}

private fun AddPaymentUiState.savedBefore(cents: Long): AddPaymentAttempt = AddPaymentAttempt.Done(
    payment = SavedPayment(direction, Money(cents), personName, undoable = emptyList()),
    shownLoans = null,
)
