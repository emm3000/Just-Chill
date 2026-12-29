package com.emm.justchill.feature.account

sealed interface AccountsPage {

    data object Loading : AccountsPage

    data object Unreadable : AccountsPage

    data class Loaded(val accounts: List<AccountRowUi>, val hasFailedRead: Boolean = false) : AccountsPage
}

internal fun AccountsPage.afterAFailedRead(): AccountsPage = when (this) {
    AccountsPage.Loading, AccountsPage.Unreadable -> AccountsPage.Unreadable
    is AccountsPage.Loaded -> copy(hasFailedRead = true)
}
