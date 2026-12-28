package com.emm.justchill.core.database.account

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.emm.justchill.core.database.AccountsQueries
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.shared.ioDispatcher
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.account.ensureNotLastAccount
import com.emm.justchill.core.domain.shared.AccountId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock

class AccountLocalDataSource(private val emmDatabase: JustChillDatabase, private val clock: Clock) {

    private val aq: AccountsQueries
        get() = emmDatabase.accountsQueries

    fun all(): Flow<List<Account>> = aq.all()
        .asFlow()
        .mapToList(ioDispatcher)
        .map { list -> list.asEntity().asExternalModel() }

    suspend fun find(accountId: String): Account? = withContext(ioDispatcher) {
        aq.find(accountId).executeAsOneOrNull()?.asEntity()?.asExternalModel()
    }

    fun default(): Flow<Account?> = aq
        .all()
        .asFlow()
        .mapToList(ioDispatcher)
        .map { list ->
            list.firstOrNull()?.asEntity()?.asExternalModel()
        }

    suspend fun create(account: AccountUpsert) = withContext(ioDispatcher) {
        val now = clock.nowMillis()
        aq.insert(
            accountId = account.accountId.value,
            name = account.name,
            type = account.type.name,
            currency = "PEN",
            updatedAt = now,
            createdAt = now,
        )
    }

    suspend fun softDelete(accountId: String): Unit = withContext(ioDispatcher) {
        val now: Long = clock.nowMillis()
        emmDatabase.transaction {
            ensureNotLastAccount(AccountId(accountId), aq.all().executeAsList().asEntity().asExternalModel())
            aq.softDelete(deletedAt = now, updatedAt = now, accountId = accountId)
        }
    }

    suspend fun update(accountId: String, account: AccountUpsert): Long = withContext(ioDispatcher) {
        aq.update(
            name = account.name,
            type = account.type.name,
            updatedAt = clock.nowMillis(),
            accountId = accountId,
        ).value
    }

    suspend fun getBalance(accountId: String): Long = withContext(ioDispatcher) {
        emmDatabase.transactionsQueries.getAccountBalance(accountId).executeAsOne()
    }
}
