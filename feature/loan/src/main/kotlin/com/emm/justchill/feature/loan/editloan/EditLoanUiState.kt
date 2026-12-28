package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.presentation.mvi.UiState
import kotlinx.datetime.LocalDate

data class EditLoanUiState(val today: LocalDate, val page: EditLoanPage = EditLoanPage.Loading) : UiState {

    val editing: EditLoanPage.Editing? get() = page as? EditLoanPage.Editing

    fun withEditing(change: EditLoanPage.Editing.() -> EditLoanPage.Editing): EditLoanUiState =
        editing?.let { shown: EditLoanPage.Editing -> copy(page = shown.change()) } ?: this
}
