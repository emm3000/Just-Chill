package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.testing.failedRead
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal class FakeMonthlyLimits : MonthlyLimitRepository {

    var changes: List<MonthlyLimit> = emptyList()
    var isReadable: Boolean = true

    override fun inForceIn(month: YearMonth): Flow<Money?> {
        if (!isReadable) return failedRead()
        val latest: MonthlyLimit? = changes.filter { it.month <= month }.maxByOrNull(MonthlyLimit::month)
        return flowOf(latest?.amount)
    }

    override fun hasEverBeenSet(): Flow<Boolean> = notNeeded()

    override suspend fun replaceFromMonthOn(limit: MonthlyLimit): Unit = notNeeded()

    private fun notNeeded(): Nothing = error("The report never asks for this")
}
