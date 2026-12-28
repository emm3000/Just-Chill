package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface LoanDetailEffect : UiEffect {
    data object NavigateToEditLoan : LoanDetailEffect
    data class SharePaymentRequest(val message: String) : LoanDetailEffect
    data object LoanDeleted : LoanDetailEffect
    data class ShowError(val message: String) : LoanDetailEffect
    data class ShowReadError(val message: String) : LoanDetailEffect
}
