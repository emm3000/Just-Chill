package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface PersonLoansEffect : UiEffect {
    data class SharePaymentRequest(val message: String) : PersonLoansEffect
    data class NavigateToLoanDetail(val loanId: String) : PersonLoansEffect
    data class ShowError(val message: String) : PersonLoansEffect
}
