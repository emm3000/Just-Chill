package com.emm.justchill.feature.category

import com.emm.justchill.core.domain.category.MovementCounts
import com.emm.justchill.core.domain.category.MovementCountsRepository
import com.emm.justchill.core.domain.shared.CategoryId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeMovementCountsRepository(
    byCategory: Map<CategoryId, Int> = emptyMap(),
    uncategorizedSpends: Int = 0,
) : MovementCountsRepository {

    val counts: MutableStateFlow<MovementCounts> = MutableStateFlow(MovementCounts(byCategory, uncategorizedSpends))

    override fun movementCounts(): Flow<MovementCounts> = counts
}
