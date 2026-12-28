package com.emm.justchill.core.domain.limit

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeMonthlyLimitRepository : MonthlyLimitRepository {

    private val limits: MutableStateFlow<List<MonthlyLimit>> = MutableStateFlow(emptyList())

    val stored: List<MonthlyLimit>
        get() = limits.value

    override fun inForceIn(month: YearMonth): Flow<Money?> = limits.map { stored: List<MonthlyLimit> ->
        stored.filter { limit: MonthlyLimit -> limit.month <= month }.maxByOrNull(MonthlyLimit::month)?.amount
    }

    override fun hasEverBeenSet(): Flow<Boolean> = limits.map { stored: List<MonthlyLimit> -> stored.isNotEmpty() }

    override suspend fun replaceFromMonthOn(limit: MonthlyLimit) {
        limits.update { stored: List<MonthlyLimit> ->
            stored.filter { other: MonthlyLimit -> other.month < limit.month } + limit
        }
    }
}
