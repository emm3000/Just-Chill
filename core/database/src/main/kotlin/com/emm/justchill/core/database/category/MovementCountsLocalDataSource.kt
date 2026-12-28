package com.emm.justchill.core.database.category

import app.cash.sqldelight.Query
import com.emm.justchill.core.database.CountPerLiveCategory
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.category.MovementCounts
import kotlinx.coroutines.flow.Flow

class MovementCountsLocalDataSource(private val ledger: LedgerDatabase) {

    fun movementCounts(): Flow<MovementCounts> =
        ledger.observe({ transactionsQueries.countPerLiveCategory() }) { rows: Query<CountPerLiveCategory> ->
            rows.executeAsList().asExternalModel()
        }
}
