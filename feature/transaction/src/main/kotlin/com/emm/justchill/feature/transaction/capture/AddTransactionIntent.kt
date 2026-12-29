package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.account.AccountSuggestion
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.mvi.UiIntent
import com.emm.justchill.feature.transaction.TakenBackMovement
import kotlinx.datetime.LocalDate

sealed interface AddTransactionIntent : UiIntent {

    sealed interface IgnoredWhileSaving : AddTransactionIntent

    data class OnKeyPressed(val key: KeypadKey) : IgnoredWhileSaving

    data class OnTransactionTypeChange(val value: TransactionType) : IgnoredWhileSaving

    data class OnDateSelected(val value: LocalDate) : IgnoredWhileSaving

    data class OnAccountSelected(val accountId: AccountId) : IgnoredWhileSaving

    data class OnAccountSuggested(val value: AccountSuggestion) : IgnoredWhileSaving

    data class OnCategoryPicked(val value: SelectableCategory) : IgnoredWhileSaving

    data object OnNoCategoryPicked : IgnoredWhileSaving

    data class OnSheetRequested(val sheet: AddTransactionSheet) : IgnoredWhileSaving

    data class OnNoteChange(val value: String) : AddTransactionIntent

    data class OnNoteClosed(val value: String) : AddTransactionIntent

    data object OnSheetDismissed : AddTransactionIntent

    data class OnPreselected(val type: TransactionType?) : AddTransactionIntent

    data class OnPadRequested(val type: TransactionType) : AddTransactionIntent

    data class OnTakenBack(val movement: TakenBackMovement) : AddTransactionIntent

    data object OnRetryClicked : AddTransactionIntent

    data object OnResumed : AddTransactionIntent

    data object OnPaused : AddTransactionIntent
}
