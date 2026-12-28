package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId

internal val yape: Account = Account(AccountId("yape"), "Yape", AccountType.Wallet)
internal val cash: Account = Account(AccountId("cash"), "Efectivo", AccountType.Cash)
internal val bcp: Account = Account(AccountId("bcp"), "BCP", AccountType.Bank)

internal fun loadedWith(vararg rows: Pair<Account, Int>): AccountsUiState = AccountsUiState(
    page = AccountsPage.Loaded(rows.map { (account: Account, count: Int) -> AccountRowUi(account, count) }),
)
