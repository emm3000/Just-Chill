package com.emm.justchill.core.database.category

import com.emm.justchill.core.database.CountPerLiveCategory
import com.emm.justchill.core.domain.category.MovementCounts
import com.emm.justchill.core.domain.shared.CategoryId

internal fun List<CountPerLiveCategory>.asExternalModel(): MovementCounts {
    val countById: Map<String?, Int> =
        associate { row: CountPerLiveCategory -> row.categoryId to row.movementCount.toInt() }
    return MovementCounts(
        byCategory = countById.mapNotNull { (id: String?, count: Int) -> id?.let { CategoryId(it) to count } }.toMap(),
        uncategorizedSpends = countById[null] ?: 0,
    )
}
