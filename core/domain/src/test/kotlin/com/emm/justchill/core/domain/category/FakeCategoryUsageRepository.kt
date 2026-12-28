package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.MonthRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Instant

internal class FakeCategoryUsageRepository(private vararg val usages: CategoryUsage) : CategoryUsageRepository {

    var requestedType: CategoryType? = null
    var requestedMonths: MonthRange? = null
    var requestedSavedBefore: Instant? = null

    override fun usagesOf(type: CategoryType, months: MonthRange, savedBefore: Instant): Flow<List<CategoryUsage>> {
        requestedType = type
        requestedMonths = months
        requestedSavedBefore = savedBefore
        return flowOf(usages.toList())
    }
}
