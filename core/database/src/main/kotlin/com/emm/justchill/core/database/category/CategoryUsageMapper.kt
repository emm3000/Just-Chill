package com.emm.justchill.core.database.category

import com.emm.justchill.core.database.UsagesOfType
import com.emm.justchill.core.database.shared.enumValueOrNull
import com.emm.justchill.core.database.shared.toOccurredAtOrNull
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUsage
import com.emm.justchill.core.domain.shared.CategoryId
import kotlin.time.Instant

internal fun UsagesOfType.asExternalModelOrNull(): CategoryUsage? {
    val type: CategoryType = enumValueOrNull<CategoryType>(categoryType) ?: return null
    return CategoryUsage(
        category = Category(CategoryId(categoryId), name, icon, color, type),
        createdAt = Instant.fromEpochMilliseconds(createdAt),
        timesUsed = timesUsed?.toInt() ?: 0,
        lastUsedAt = lastUsedAt?.toOccurredAtOrNull(),
        lastSavedAt = lastSavedAt?.let(Instant::fromEpochMilliseconds),
        latestMovementAt = latestMovementAt?.toOccurredAtOrNull(),
    )
}
