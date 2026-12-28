package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface PersonLoansIntent : UiIntent {
    data object ScreenShown : PersonLoansIntent
    data object ScreenResumed : PersonLoansIntent
    data object RetryClicked : PersonLoansIntent
    data object PaymentRequestClicked : PersonLoansIntent
    data object PaymentClicked : PersonLoansIntent
    data object OtherDirectionClicked : PersonLoansIntent
    data class LoanClicked(val loanId: String) : PersonLoansIntent
}
