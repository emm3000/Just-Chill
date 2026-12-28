package com.emm.justchill.core.database.category

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUsage
import com.emm.justchill.core.domain.category.CategoryUsageRepository
import com.emm.justchill.core.domain.shared.MonthRange
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

class DefaultCategoryUsageRepository(private val localDataSource: CategoryUsageLocalDataSource) :
    CategoryUsageRepository {

    override fun usagesOf(type: CategoryType, months: MonthRange, savedBefore: Instant): Flow<List<CategoryUsage>> =
        localDataSource.usagesOf(type, months, savedBefore).catchAsDomainException()
}
