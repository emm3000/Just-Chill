package com.emm.justchill.core.domain.limit

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.coroutines.flow.Flow

interface MonthlyLimitRepository {

    fun inForceIn(month: YearMonth): Flow<Money?>

    fun hasEverBeenSet(): Flow<Boolean>

    suspend fun replaceFromMonthOn(limit: MonthlyLimit)
}
