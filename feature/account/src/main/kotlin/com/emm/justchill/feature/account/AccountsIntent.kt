package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface AccountsIntent : UiIntent {
    data class ScreenVisibilityChanged(val isShown: Boolean) : AccountsIntent

    data class OnEditClick(val account: Account) : AccountsIntent
    data class OnEditNameChange(val value: String) : AccountsIntent
    data object OnEditConfirm : AccountsIntent
    data object OnEditDismiss : AccountsIntent

    data class OnDeleteClick(val account: Account) : AccountsIntent
    data object OnDeleteConfirm : AccountsIntent
    data object OnDeleteDismiss : AccountsIntent
}
