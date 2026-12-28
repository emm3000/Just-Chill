package com.emm.justchill.shell

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal class BreakableCategoryRepository : CategoryRepository {

    var canWrite: Boolean = true

    override fun all(): Flow<List<Category>> = flowOf(emptyList())

    override suspend fun count(): Long = 0L

    override suspend fun create(categoryUpsert: CategoryUpsert): Unit = write()

    override suspend fun update(categoryId: CategoryId, categoryUpdate: CategoryUpdate): Unit = write()

    override suspend fun delete(categoryId: CategoryId): Unit = write()

    private fun write() {
        if (!canWrite) throw DomainException.DatabaseError(IllegalStateException("disk full"))
    }
}
