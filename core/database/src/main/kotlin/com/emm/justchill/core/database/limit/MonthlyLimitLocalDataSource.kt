package com.emm.justchill.core.database.limit

import app.cash.sqldelight.Query
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.Monthly_limits
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.toYearMonthText
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock

class MonthlyLimitLocalDataSource(private val ledger: LedgerDatabase, private val clock: Clock) {

    fun inForceIn(month: YearMonth): Flow<Money?> =
        ledger.observe({ monthly_limitsQueries.inForceIn(month.toYearMonthText()) }) { rows: Query<Monthly_limits> ->
            rows.executeAsOneOrNull()?.asExternalModelOrNull()?.amount
        }

    fun hasLiveRow(): Flow<Boolean> = ledger.observe({ monthly_limitsQueries.hasLiveRow() }) { rows: Query<Boolean> ->
        rows.executeAsOne()
    }

    suspend fun replaceFromMonthOn(limit: MonthlyLimit): Unit = ledger.onIo {
        val now: Long = clock.nowMillis()
        transaction {
            monthly_limitsQueries.softDeleteAfter(now, now, month = limit.month.toYearMonthText())
            monthly_limitsQueries.save(limit, now)
        }
    }
}
