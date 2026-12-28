package com.emm.justchill.core.database.account

import app.cash.sqldelight.Query
import com.emm.justchill.core.database.Accounts
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.account.ensureNotLastAccount
import com.emm.justchill.core.domain.shared.AccountId
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock

class AccountLocalDataSource(private val ledger: LedgerDatabase, private val clock: Clock) {

    fun all(): Flow<List<Account>> = ledger.observe({ accountsQueries.all() }) { rows: Query<Accounts> ->
        rows.executeAsList().asEntity().asExternalModel()
    }

    suspend fun find(accountId: String): Account? = ledger.onIo {
        accountsQueries.find(accountId).executeAsOneOrNull()?.asEntity()?.asExternalModel()
    }

    fun default(): Flow<Account?> = ledger.observe({ accountsQueries.all() }) { rows: Query<Accounts> ->
        rows.executeAsList().firstOrNull()?.asEntity()?.asExternalModel()
    }

    suspend fun create(account: AccountUpsert) = ledger.onIo {
        val now = clock.nowMillis()
        accountsQueries.insert(
            accountId = account.accountId.value,
            name = account.name,
            type = account.type.name,
            currency = "PEN",
            updatedAt = now,
            createdAt = now,
        )
    }

    suspend fun softDelete(accountId: String): Unit = ledger.onIo {
        val now: Long = clock.nowMillis()
        transaction {
            val live: List<Account> = accountsQueries.all().executeAsList().asEntity().asExternalModel()
            ensureNotLastAccount(AccountId(accountId), live)
            accountsQueries.softDelete(deletedAt = now, updatedAt = now, accountId = accountId)
        }
    }

    suspend fun update(accountId: String, account: AccountUpsert): Long = ledger.onIo {
        accountsQueries.update(
            name = account.name,
            type = account.type.name,
            updatedAt = clock.nowMillis(),
            accountId = accountId,
        ).value
    }

    suspend fun getBalance(accountId: String): Long = ledger.onIo {
        transactionsQueries.getAccountBalance(accountId).executeAsOne()
    }
}
