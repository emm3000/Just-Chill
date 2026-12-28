package com.emm.justchill.core.database.account

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.database.shared.ensureRowChanged
import com.emm.justchill.core.database.shared.safeDbRead
import com.emm.justchill.core.database.shared.safeDbWrite
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import kotlinx.coroutines.flow.Flow

class DefaultAccountRepository(private val localDataSource: AccountLocalDataSource) : AccountRepository {

    override fun all(): Flow<List<Account>> = localDataSource.all().catchAsDomainException()

    override suspend fun find(accountId: AccountId): Account? = safeDbRead {
        localDataSource.find(accountId.value)
    }

    override fun default(): Flow<Account?> = localDataSource.default().catchAsDomainException()

    override suspend fun create(account: AccountUpsert): Unit = safeDbWrite {
        localDataSource.create(account)
    }

    override suspend fun delete(accountId: AccountId): Unit = safeDbWrite {
        localDataSource.softDelete(accountId.value)
    }

    override suspend fun update(accountId: AccountId, account: AccountUpsert): Unit = safeDbWrite {
        ensureRowChanged(localDataSource.update(accountId.value, account), entity = "Account")
    }
}
