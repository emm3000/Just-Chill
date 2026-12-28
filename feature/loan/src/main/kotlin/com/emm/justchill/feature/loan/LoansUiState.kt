package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.loan.PersonBalanceUi
import com.emm.justchill.core.presentation.mvi.UiState

data class LoansUiState(
    val isLoaded: Boolean = false,
    val hasReadFailed: Boolean = false,
    val people: List<PersonBalanceUi> = emptyList(),
) : UiState {

    val isUnreadable: Boolean get() = hasReadFailed && !isLoaded

    val isOutdated: Boolean get() = hasReadFailed && isLoaded
}
