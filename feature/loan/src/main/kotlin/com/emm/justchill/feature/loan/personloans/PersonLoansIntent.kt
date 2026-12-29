package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface PersonLoansIntent : UiIntent {
    data object ScreenShown : PersonLoansIntent
    data object ScreenResumed : PersonLoansIntent
    data object RetryClicked : PersonLoansIntent
    data object PaymentRequestClicked : PersonLoansIntent
    data object PaymentRequestDismissed : PersonLoansIntent
    data object PaymentRequestChangeClicked : PersonLoansIntent
    data class PaymentRequestTextChanged(val text: String) : PersonLoansIntent
    data class PaymentRequestSendClicked(val typedText: String?) : PersonLoansIntent
    data class PaymentRequestCopyClicked(val typedText: String?) : PersonLoansIntent
    data object PaymentClicked : PersonLoansIntent
    data object OtherDirectionClicked : PersonLoansIntent
    data class RecordClicked(val record: LoanRecord) : PersonLoansIntent
}
