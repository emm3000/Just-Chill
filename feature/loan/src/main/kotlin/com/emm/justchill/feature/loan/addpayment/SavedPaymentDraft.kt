package com.emm.justchill.feature.loan.addpayment

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.feature.loan.keepDraft
import com.emm.justchill.feature.loan.withReadableDraftIn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

@Serializable
internal data class SavedPaymentDraft(
    val amount: String = "",
    val method: PaymentMethod = PaymentMethod.Cash,
    val date: LocalDate? = null,
    val note: String = "",
    val typedNote: String? = null,
    val takenBackTime: LocalTime? = null,
    val paymentId: String? = null,
    val sheet: AddPaymentSheet? = null,
    val savedCents: Long? = null,
    val isAlreadyNoted: Boolean = false,
)

internal fun SavedStateHandle.keepDraftOf(state: AddPaymentUiState) {
    keepDraft(
        SavedPaymentDraft(
            amount = state.typed.text,
            method = state.method,
            date = state.date,
            note = state.note,
            typedNote = state.typedNote,
            takenBackTime = state.takenBackTime,
            paymentId = state.paymentId?.value,
            sheet = state.openSheet,
            savedCents = (state.attempt as? AddPaymentAttempt.Done)?.payment?.amount?.cents,
            isAlreadyNoted = state.attempt is AddPaymentAttempt.AlreadyNoted,
        ),
    )
}

internal fun AddPaymentUiState.withDraftIn(savedState: SavedStateHandle): AddPaymentUiState =
    withReadableDraftIn(savedState, AddPaymentUiState::showing)

private fun AddPaymentUiState.showing(draft: SavedPaymentDraft): AddPaymentUiState = copy(
    typed = TypedAmount(draft.amount),
    method = draft.method,
    date = draft.date,
    note = draft.note,
    typedNote = draft.typedNote,
    takenBackTime = draft.takenBackTime,
    paymentId = draft.paymentId?.let(::LoanPaymentId),
    openSheet = draft.sheet,
    attempt = attemptIn(draft),
)

private fun AddPaymentUiState.attemptIn(draft: SavedPaymentDraft): AddPaymentAttempt = when {
    draft.savedCents != null -> savedBefore(draft.savedCents)
    draft.isAlreadyNoted -> AddPaymentAttempt.AlreadyNoted(canNoteAnother = false)
    else -> AddPaymentAttempt.None
}

private fun AddPaymentUiState.savedBefore(cents: Long): AddPaymentAttempt = AddPaymentAttempt.Done(
    payment = SavedPayment(direction, Money(cents), personName, undoable = null),
    shownLoans = null,
)
