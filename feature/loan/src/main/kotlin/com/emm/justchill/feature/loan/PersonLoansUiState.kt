package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.mvi.UiState

data class PersonLoansUiState(
    val personName: String,
    val isLoaded: Boolean = false,
    val hasReadFailed: Boolean = false,
    val totals: PersonTotalsUi? = null,
    val loans: List<LoanRowUi> = emptyList(),
) : UiState {

    val isUnreadable: Boolean get() = hasReadFailed && !isLoaded

    val isOutdated: Boolean get() = hasReadFailed && isLoaded
}
