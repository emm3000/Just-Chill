package com.emm.justchill.core.database.category

import app.cash.sqldelight.Query
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.UsagesOfType
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUsage
import com.emm.justchill.core.domain.shared.MonthRange
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

class CategoryUsageLocalDataSource(private val ledger: LedgerDatabase) {

    fun usagesOf(type: CategoryType, months: MonthRange, savedBefore: Instant): Flow<List<CategoryUsage>> =
        ledger.observe(
            {
                categoriesQueries.usagesOfType(
                    startInclusive = months.startInclusive,
                    endExclusive = months.endExclusive,
                    savedBefore = savedBefore.toEpochMilliseconds(),
                    type = type.name,
                )
            },
        ) { rows: Query<UsagesOfType> -> rows.executeAsList().mapNotNull(UsagesOfType::asExternalModelOrNull) }
}
