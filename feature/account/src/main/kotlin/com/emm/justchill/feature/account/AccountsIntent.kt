package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.presentation.account.AccountSuggestion
import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface AccountsIntent : UiIntent {

    data object ScreenShown : AccountsIntent

    data object RetryClicked : AccountsIntent

    data class SuggestionClicked(val suggestion: AccountSuggestion) : AccountsIntent

    data object OtherClicked : AccountsIntent

    data class AccountClicked(val account: Account) : AccountsIntent

    data class NameChanged(val value: String) : AccountsIntent

    sealed interface OfTheEditor : AccountsIntent

    data class NameRefused(val value: String) : OfTheEditor

    data class TypeSelected(val type: AccountType) : OfTheEditor

    data class SaveClicked(val name: String) : OfTheEditor

    data object DeleteClicked : OfTheEditor

    data object EditorDismissed : OfTheEditor
}
