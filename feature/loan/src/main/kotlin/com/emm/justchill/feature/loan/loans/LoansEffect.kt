package com.emm.justchill.feature.loan.loans

import com.emm.justchill.core.presentation.mvi.UiEffect

sealed interface LoansEffect : UiEffect {
    data class NavigateToPerson(val personKey: String, val personName: String) : LoansEffect
    data object NavigateToAddLoan : LoansEffect
}
