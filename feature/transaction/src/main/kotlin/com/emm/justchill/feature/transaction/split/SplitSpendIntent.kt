package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface SplitSpendIntent : UiIntent {

    sealed interface SplitEdit : SplitSpendIntent

    data class NameTyped(val name: String, val rewriteCount: Int) : SplitEdit

    data class TypedPersonAdded(val name: String, val rewriteCount: Int) : SplitEdit

    data class KnownPersonClicked(val name: String) : SplitEdit

    data class PersonRemoved(val name: String) : SplitEdit

    data class ShareClicked(val name: String) : SplitEdit

    data class ShareTyped(val amount: Money) : SplitEdit

    data object EqualSharesClicked : SplitEdit

    data object SaveClicked : SplitSpendIntent

    data object RetryClicked : SplitSpendIntent

    data class BackClicked(val typedName: String) : SplitSpendIntent

    data object LeaveConfirmed : SplitSpendIntent

    data object LeaveDismissed : SplitSpendIntent
}
