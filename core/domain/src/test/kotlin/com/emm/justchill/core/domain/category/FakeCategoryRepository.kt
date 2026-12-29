package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FakeCategoryRepository(var stored: List<Category> = emptyList()) : CategoryRepository {

    var isReadable: Boolean = true
    var lastCreated: CategoryUpsert? = null
    var lastUpdatedId: CategoryId? = null
    var lastUpdate: CategoryUpdate? = null
    var lastDeleted: CategoryId? = null

    override fun all(): Flow<List<Category>> = flow {
        if (!isReadable) {
            throw DomainException.DatabaseReadError(
                IllegalStateException("disk I/O error"),
                isDefect = true,
            )
        }
        emit(stored)
    }

    override suspend fun create(categoryUpsert: CategoryUpsert) {
        lastCreated = categoryUpsert
    }

    override suspend fun update(categoryId: CategoryId, categoryUpdate: CategoryUpdate) {
        lastUpdatedId = categoryId
        lastUpdate = categoryUpdate
    }

    override suspend fun delete(categoryId: CategoryId) {
        lastDeleted = categoryId
    }
}
