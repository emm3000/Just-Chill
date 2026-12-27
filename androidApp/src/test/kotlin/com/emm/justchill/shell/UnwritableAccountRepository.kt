package com.emm.justchill.shell

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal class UnwritableAccountRepository : AccountRepository {

    override fun all(): Flow<List<Account>> = flowOf(emptyList())

    override suspend fun find(accountId: AccountId): Account? = null

    override fun default(): Flow<Account?> = flowOf(null)

    override suspend fun create(account: AccountUpsert): Unit = failToWrite()

    override suspend fun update(accountId: AccountId, account: AccountUpsert): Unit = failToWrite()

    override suspend fun delete(accountId: AccountId): Unit = failToWrite()

    private fun failToWrite(): Nothing = throw DomainException.DatabaseError(IllegalStateException("disk full"))
}
