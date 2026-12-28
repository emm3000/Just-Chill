package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.mvi.UiIntent
import kotlinx.datetime.LocalDate

sealed interface AddTransactionIntent : UiIntent {

    sealed interface IgnoredWhileSaving : AddTransactionIntent

    data class OnKeyPressed(val key: KeypadKey) : IgnoredWhileSaving

    data class OnNoteChange(val value: String) : IgnoredWhileSaving

    data class OnTransactionTypeChange(val value: TransactionType) : IgnoredWhileSaving

    data class OnDateSelected(val value: LocalDate) : IgnoredWhileSaving

    data class OnAccountSelected(val value: Account) : IgnoredWhileSaving

    data class OnCategoryPicked(val value: SelectableCategory) : IgnoredWhileSaving

    data class OnSheetRequested(val sheet: AddTransactionSheet) : IgnoredWhileSaving

    data object OnSheetDismissed : AddTransactionIntent

    data class OnPreselected(val accountId: String?, val type: TransactionType?) : AddTransactionIntent

    data object OnRetryClicked : AddTransactionIntent

    data object OnResumed : AddTransactionIntent
}
