package com.emm.justchill.core.domain.transaction

import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.coroutines.flow.Flow

interface MonthLedgerRepository {

    fun observe(month: YearMonth): Flow<MonthLedger>
}
