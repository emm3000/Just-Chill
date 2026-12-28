package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal class ReadOnlyAccountRepository(private val accounts: Flow<List<Account>> = flowOf(emptyList())) :
    AccountRepository {

    override fun all(): Flow<List<Account>> = accounts

    override suspend fun find(accountId: AccountId): Account? =
        accounts.first().find { account: Account -> account.accountId == accountId }

    override fun default(): Flow<Account?> = accounts.map { read: List<Account> -> read.firstOrNull() }

    override suspend fun create(account: AccountUpsert): Unit = refuse()

    override suspend fun update(accountId: AccountId, account: AccountUpsert): Unit = refuse()

    override suspend fun delete(accountId: AccountId): Unit = refuse()

    private fun refuse(): Nothing = error("Ajustes writes no account")
}
