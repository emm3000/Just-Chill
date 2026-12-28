package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.presentation.mvi.UiState
import kotlinx.datetime.LocalDate

data class EditTransactionUiState(val today: LocalDate, val page: EditTransactionPage = EditTransactionPage.Loading) :
    UiState {

    val editing: EditTransactionPage.Editing? get() = page as? EditTransactionPage.Editing

    fun withEditing(change: EditTransactionPage.Editing.() -> EditTransactionPage.Editing): EditTransactionUiState =
        editing?.let { shown: EditTransactionPage.Editing -> copy(page = shown.change()) } ?: this
}
