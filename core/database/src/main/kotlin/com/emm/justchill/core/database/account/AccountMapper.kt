package com.emm.justchill.core.database.account

import com.emm.justchill.core.database.Accounts
import com.emm.justchill.core.database.shared.enumValueOrNull
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId

fun Accounts.asExternalModel(): Account = Account(
    accountId = AccountId(accountId),
    name = name,
    type = enumValueOrNull<AccountType>(type) ?: AccountType.Bank,
)

fun List<Accounts>.asExternalModel(): List<Account> = map(Accounts::asExternalModel)
