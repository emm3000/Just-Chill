package com.emm.justchill.feature.loan.loans

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.feature.loan.FailedRead
import kotlinx.datetime.LocalDate

data class LoansUiState(
    val today: LocalDate,
    val balances: List<DirectedPersonBalance>? = null,
    val failedRead: FailedRead? = null,
) : UiState {

    val page: LoansPageUi = when {
        balances.isNullOrEmpty() && failedRead != null -> {
            LoansPageUi.Unreadable(isRetrying = failedRead == FailedRead.Retrying)
        }

        balances == null -> LoansPageUi.Loading

        balances.isEmpty() -> LoansPageUi.Empty

        else -> LoansPageUi.People(balances = balances.toUi(today), failedRead = failedRead)
    }
}
