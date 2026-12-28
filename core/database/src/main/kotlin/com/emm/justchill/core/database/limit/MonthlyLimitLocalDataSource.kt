package com.emm.justchill.core.database.limit

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.Monthly_limits
import com.emm.justchill.core.database.Monthly_limitsQueries
import com.emm.justchill.core.database.shared.ioDispatcher
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.toYearMonthText
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock

class MonthlyLimitLocalDataSource(private val emmDatabase: JustChillDatabase, private val clock: Clock) {

    private val mlq: Monthly_limitsQueries
        get() = emmDatabase.monthly_limitsQueries

    fun inForceIn(month: YearMonth): Flow<Money?> = mlq.inForceIn(month.toYearMonthText())
        .asFlow()
        .mapToOneOrNull(ioDispatcher)
        .map { row: Monthly_limits? -> row?.asExternalModelOrNull()?.amount }

    fun hasLiveRow(): Flow<Boolean> = mlq.hasLiveRow()
        .asFlow()
        .mapToOne(ioDispatcher)

    suspend fun replaceFromMonthOn(limit: MonthlyLimit): Unit = withContext(ioDispatcher) {
        val now: Long = clock.nowMillis()
        emmDatabase.transaction {
            mlq.softDeleteAfter(deletedAt = now, updatedAt = now, month = limit.month.toYearMonthText())
            mlq.save(limit, now)
        }
    }
}
