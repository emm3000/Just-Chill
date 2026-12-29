package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.mvi.UiIntent
import kotlinx.datetime.LocalDate

sealed interface EditTransactionIntent : UiIntent {

    sealed interface MovementEdit : EditTransactionIntent

    data class AmountTyped(val amount: Money) : MovementEdit

    data class CategoryPicked(val category: SelectableCategory) : MovementEdit

    data object CategoryRemoved : MovementEdit

    data class AccountPicked(val accountId: AccountId) : MovementEdit

    data class DayPicked(val date: LocalDate) : MovementEdit

    data object EditsDiscarded : MovementEdit

    data class CategoryCreated(val category: SelectableCategory) : EditTransactionIntent

    sealed interface FieldTold : EditTransactionIntent

    data class NoteChanged(val note: String) : FieldTold

    data class NoteClosed(val note: String) : FieldTold

    data class SheetRequested(val sheet: EditTransactionSheet) : EditTransactionIntent

    data object SheetDismissed : EditTransactionIntent

    data object SaveClicked : EditTransactionIntent

    data object DeleteClicked : EditTransactionIntent

    data object SplitClicked : EditTransactionIntent

    data object BackClicked : EditTransactionIntent

    data object LeaveConfirmed : EditTransactionIntent

    data object RetryClicked : EditTransactionIntent
}
