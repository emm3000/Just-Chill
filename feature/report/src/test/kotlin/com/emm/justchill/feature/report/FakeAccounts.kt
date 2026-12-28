package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeAccounts(accounts: List<Account>) : AccountRepository {

    private val stored: MutableStateFlow<List<Account>> = MutableStateFlow(accounts)

    var accounts: List<Account> by stored::value

    override fun all(): Flow<List<Account>> = stored

    override suspend fun find(accountId: AccountId): Account? = notNeeded()

    override fun default(): Flow<Account?> = notNeeded()

    override suspend fun create(account: AccountUpsert): Unit = notNeeded()

    override suspend fun update(accountId: AccountId, account: AccountUpsert): Unit = notNeeded()

    override suspend fun delete(accountId: AccountId): Unit = notNeeded()

    private fun notNeeded(): Nothing = error("The report never asks for this")
}
