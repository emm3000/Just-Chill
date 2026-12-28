package com.emm.justchill.feature.loan.loans

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface LoansIntent : UiIntent {
    data object ScreenShown : LoansIntent
    data object RetryClicked : LoansIntent
    data object AddLoanClicked : LoansIntent
    data class PersonClicked(val personKey: String, val personName: String, val direction: LoanDirection) : LoansIntent
}
