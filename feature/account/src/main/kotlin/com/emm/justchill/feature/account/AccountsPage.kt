package com.emm.justchill.feature.account

sealed interface AccountsPage {

    data object Loading : AccountsPage

    data class Failed(val isRetrying: Boolean = false) : AccountsPage

    data class Loaded(
        val accounts: List<AccountRowUi>,
        val freshness: AccountsFreshness = AccountsFreshness.UpToDate,
    ) : AccountsPage
}

internal val AccountsPage.hasFailedRead: Boolean
    get() = when (this) {
        AccountsPage.Loading -> false
        is AccountsPage.Failed -> true
        is AccountsPage.Loaded -> freshness != AccountsFreshness.UpToDate
    }

internal fun AccountsPage.afterAFailedRead(): AccountsPage = when (this) {
    AccountsPage.Loading, is AccountsPage.Failed -> AccountsPage.Failed()
    is AccountsPage.Loaded -> copy(freshness = AccountsFreshness.Outdated)
}

internal fun AccountsPage.whileItRetries(): AccountsPage = when (this) {
    AccountsPage.Loading, is AccountsPage.Failed -> AccountsPage.Failed(isRetrying = true)
    is AccountsPage.Loaded -> copy(freshness = AccountsFreshness.RetryingOutdated)
}
