package com.emm.justchill.core.database.category

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.emm.justchill.core.database.TransactionsQueries
import com.emm.justchill.core.database.shared.ioDispatcher
import com.emm.justchill.core.domain.category.MovementCounts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MovementCountsLocalDataSource(private val tq: TransactionsQueries) {

    fun movementCounts(): Flow<MovementCounts> = tq.countPerLiveCategory()
        .asFlow()
        .mapToList(ioDispatcher)
        .map { rows -> rows.asExternalModel() }
}
