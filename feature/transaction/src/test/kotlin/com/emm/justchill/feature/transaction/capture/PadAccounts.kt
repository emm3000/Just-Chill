package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import kotlinx.coroutines.flow.Flow

internal class PadAccounts(private val accounts: Flow<List<Account>>) : AccountRepository {

    override fun all(): Flow<List<Account>> = accounts

    override suspend fun find(accountId: AccountId): Account? = error(OUTSIDE_THE_PAD)

    override fun default(): Flow<Account?> = error(OUTSIDE_THE_PAD)

    override suspend fun create(account: AccountUpsert): Unit = error(OUTSIDE_THE_PAD)

    override suspend fun update(accountId: AccountId, account: AccountUpsert): Unit = error(OUTSIDE_THE_PAD)

    override suspend fun delete(accountId: AccountId): Unit = error(OUTSIDE_THE_PAD)
}
