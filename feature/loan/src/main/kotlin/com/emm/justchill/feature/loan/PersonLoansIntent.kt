package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface PersonLoansIntent : UiIntent {
    data class ScreenVisibilityChanged(val isShown: Boolean) : PersonLoansIntent
    data object ScreenResumed : PersonLoansIntent
    data object OnPaymentRequestClick : PersonLoansIntent
    data class OnLoanClick(val loanId: String) : PersonLoansIntent
}
