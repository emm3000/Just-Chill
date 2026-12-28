package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.core.presentation.mvi.UiState
import kotlinx.datetime.LocalDate

data class EditPaymentUiState(val today: LocalDate, val page: EditPaymentPage = EditPaymentPage.Loading) : UiState {

    val editing: EditPaymentPage.Editing? get() = page as? EditPaymentPage.Editing

    fun withEditing(change: EditPaymentPage.Editing.() -> EditPaymentPage.Editing): EditPaymentUiState =
        editing?.let { shown: EditPaymentPage.Editing -> copy(page = shown.change()) } ?: this
}
