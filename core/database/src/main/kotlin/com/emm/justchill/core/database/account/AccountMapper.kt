package com.emm.justchill.core.database.account

import com.emm.justchill.core.database.Accounts
import com.emm.justchill.core.database.shared.enumValueOrNull
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId

fun Accounts.asEntity() = AccountEntity(
    accountId = accountId,
    name = name,
    type = type,
    updatedAt = updatedAt,
    createdAt = createdAt,
)

fun List<Accounts>.asEntity() = map(Accounts::asEntity)

fun AccountEntity.asExternalModel() = Account(
    accountId = AccountId(accountId),
    name = name,
    type = enumValueOrNull<AccountType>(type) ?: AccountType.Bank,
)

fun List<AccountEntity>.asExternalModel() = map(AccountEntity::asExternalModel)
