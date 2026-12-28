package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.MonthLedger
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onStart
import kotlin.time.Duration

internal class SlowMonthLedgerRepository(
    private val ledger: MonthLedgerRepository,
    private val delays: Map<YearMonth, Duration>,
) : MonthLedgerRepository {

    override fun observe(month: YearMonth): Flow<MonthLedger> =
        ledger.observe(month).onStart { delay(delays[month] ?: Duration.ZERO) }
}
