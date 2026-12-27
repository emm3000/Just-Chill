package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.mvi.UiState

data class PersonLoansUiState(
    val personName: String,
    val isLoaded: Boolean = false,
    val totals: PersonTotalsUi? = null,
    val loans: List<LoanRowUi> = emptyList(),
) : UiState
