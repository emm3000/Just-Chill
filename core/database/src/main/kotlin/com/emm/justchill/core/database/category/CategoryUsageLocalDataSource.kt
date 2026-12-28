package com.emm.justchill.core.database.category

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.UsagesOfType
import com.emm.justchill.core.database.shared.ioDispatcher
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUsage
import com.emm.justchill.core.domain.shared.MonthRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

class CategoryUsageLocalDataSource(private val emmDatabase: JustChillDatabase) {

    fun usagesOf(type: CategoryType, months: MonthRange, savedBefore: Instant): Flow<List<CategoryUsage>> =
        emmDatabase.categoriesQueries
            .usagesOfType(
                startInclusive = months.startInclusive,
                endExclusive = months.endExclusive,
                savedBefore = savedBefore.toEpochMilliseconds(),
                type = type.name,
            )
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows: List<UsagesOfType> -> rows.mapNotNull(UsagesOfType::asExternalModelOrNull) }
}
