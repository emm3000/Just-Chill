package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.presentation.mvi.UiState
import kotlinx.datetime.LocalDate

data class EditTransactionUiState(
    val today: LocalDate,
    val page: EditTransactionPage = EditTransactionPage.Loading,
) : UiState
