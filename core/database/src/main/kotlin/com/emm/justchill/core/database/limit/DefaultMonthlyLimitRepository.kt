package com.emm.justchill.core.database.limit

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.database.shared.safeDbWrite
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.coroutines.flow.Flow

class DefaultMonthlyLimitRepository(private val localDataSource: MonthlyLimitLocalDataSource) :
    MonthlyLimitRepository {

    override fun inForceIn(month: YearMonth): Flow<Money?> = localDataSource.inForceIn(month).catchAsDomainException()

    override fun hasEverBeenSet(): Flow<Boolean> = localDataSource.hasLiveRow().catchAsDomainException()

    override suspend fun replaceFromMonthOn(limit: MonthlyLimit): Unit = safeDbWrite {
        localDataSource.replaceFromMonthOn(limit)
    }
}
