package com.emm.justchill.core.testing

import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeMonthlyLimits : MonthlyLimitRepository {

    private val stored: MutableStateFlow<List<MonthlyLimit>> = MutableStateFlow(emptyList())

    var changes: List<MonthlyLimit> by stored::value
    var isReadable: Boolean = true
    var refusal: DomainException? = null
    var heldWrite: CompletableDeferred<Unit>? = null

    var writes: Int = 0
        private set

    override fun inForceIn(month: YearMonth): Flow<Money?> {
        if (!isReadable) return failedRead()
        return stored.map { limits: List<MonthlyLimit> ->
            limits.filter { it.month <= month }.maxByOrNull(MonthlyLimit::month)?.amount
        }
    }

    override fun hasEverBeenSet(): Flow<Boolean> = stored.map(List<MonthlyLimit>::isNotEmpty)

    override suspend fun replaceFromMonthOn(limit: MonthlyLimit) {
        writes++
        heldWrite?.await()
        refusal?.let { failure: DomainException -> throw failure }
        changes = changes.filter { other: MonthlyLimit -> other.month < limit.month } + limit
    }
}
