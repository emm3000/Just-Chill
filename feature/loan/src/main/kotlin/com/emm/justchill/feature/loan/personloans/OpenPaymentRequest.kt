package com.emm.justchill.feature.loan.personloans

import androidx.compose.runtime.Composable

@Composable
internal fun OpenPaymentRequest(state: PersonLoansUiState, onIntent: (PersonLoansIntent) -> Unit) {
    val draft: PaymentRequestDraft = state.requestDraft ?: return
    val text: String = state.requestText ?: return

    PaymentRequestSheet(
        personName = state.personName,
        text = text,
        isBeingChanged = draft.isBeingChanged,
        onIntent = onIntent,
    )
}
