package com.emm.justchill.feature.loan.loans

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface LoansEffect : UiEffect {
    data class NavigateToPerson(val personKey: String, val personName: String, val direction: LoanDirection) :
        LoansEffect

    data object NavigateToAddLoan : LoansEffect
}
