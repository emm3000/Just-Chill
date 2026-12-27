package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface AddAccountIntent : UiIntent {

    data class OnNameChange(val value: String) : AddAccountIntent

    data class OnTypeChange(val value: AccountType) : AddAccountIntent

    data object OnTypeSheetRequested : AddAccountIntent

    data object OnTypeSheetDismissed : AddAccountIntent

    data object OnSave : AddAccountIntent
}
