package com.emm.justchill.core.database.account

import app.cash.sqldelight.Query
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.MovementsPerAccount
import com.emm.justchill.core.domain.shared.AccountId
import kotlinx.coroutines.flow.Flow

class AccountMovementCountsLocalDataSource(private val ledger: LedgerDatabase) {

    fun movementCounts(): Flow<Map<AccountId, Int>> =
        ledger.observe({ accountsQueries.movementsPerAccount() }) { rows: Query<MovementsPerAccount> ->
            rows.executeAsList().associate { row: MovementsPerAccount ->
                AccountId(row.accountId) to row.movementCount.toInt()
            }
        }
}
