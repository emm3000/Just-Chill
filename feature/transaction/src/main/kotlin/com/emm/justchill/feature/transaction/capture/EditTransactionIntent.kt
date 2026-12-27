package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.mvi.UiIntent
import kotlinx.datetime.LocalDate

sealed interface EditTransactionIntent : UiIntent {

    data class OnAmountChange(val value: String) : EditTransactionIntent

    data class OnDescriptionChange(val value: String) : EditTransactionIntent

    data class OnNoteFocusChange(val isFocused: Boolean) : EditTransactionIntent

    data class OnTransactionTypeChange(val value: TransactionType) : EditTransactionIntent

    data class OnDateSelected(val value: LocalDate) : EditTransactionIntent

    data class OnAccountSelected(val value: Account) : EditTransactionIntent

    data class OnCategorySelected(val value: SelectableCategory) : EditTransactionIntent

    data class OnNewValueFromOthers(val value: SelectableCategory) : EditTransactionIntent

    data object OnSave : EditTransactionIntent

    sealed interface Deletion : EditTransactionIntent

    data object OnDeleteClick : Deletion

    data object OnDeleteConfirm : Deletion

    data object OnDeleteDismiss : Deletion

    data class OnSheetRequested(val sheet: TransactionSheet) : EditTransactionIntent

    data object OnSheetDismissed : EditTransactionIntent
}
