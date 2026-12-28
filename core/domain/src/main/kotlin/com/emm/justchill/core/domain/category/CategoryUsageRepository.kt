package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.MonthRange
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

interface CategoryUsageRepository {

    fun usagesOf(type: CategoryType, months: MonthRange, savedBefore: Instant): Flow<List<CategoryUsage>>
}
