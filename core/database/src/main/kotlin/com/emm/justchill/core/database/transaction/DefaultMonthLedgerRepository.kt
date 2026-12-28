package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.MonthLedger
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import kotlinx.coroutines.flow.Flow

class DefaultMonthLedgerRepository(private val localDataSource: MonthLedgerLocalDataSource) : MonthLedgerRepository {

    override fun observe(month: YearMonth): Flow<MonthLedger> = localDataSource.observe(month)
        .catchAsDomainException()
}
