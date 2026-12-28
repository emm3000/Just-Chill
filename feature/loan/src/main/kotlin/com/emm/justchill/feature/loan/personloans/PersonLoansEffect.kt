package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface PersonLoansEffect : UiEffect {
    data class SharePaymentRequest(val message: String) : PersonLoansEffect
    data class NavigateToLoanDetail(val loanId: String) : PersonLoansEffect
    data class NavigateToOtherDirection(val personName: String, val direction: LoanDirection) : PersonLoansEffect
}
