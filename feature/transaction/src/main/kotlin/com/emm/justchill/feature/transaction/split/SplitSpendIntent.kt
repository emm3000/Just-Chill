package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface SplitSpendIntent : UiIntent {

    data class OnNameChange(val value: String) : SplitSpendIntent

    data object OnPersonAdd : SplitSpendIntent

    data class OnKnownPersonAdd(val name: String) : SplitSpendIntent

    data class OnPersonRemove(val name: String) : SplitSpendIntent

    data class OnShareClick(val name: String) : SplitSpendIntent

    data class OnShareChange(val digits: String) : SplitSpendIntent

    data object OnShareDismiss : SplitSpendIntent

    data object OnEqualShares : SplitSpendIntent

    data object OnConfirm : SplitSpendIntent
}
