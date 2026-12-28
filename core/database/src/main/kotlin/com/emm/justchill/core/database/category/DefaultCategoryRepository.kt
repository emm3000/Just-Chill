package com.emm.justchill.core.database.category

import com.emm.justchill.core.database.shared.catchAsDomainException
import com.emm.justchill.core.database.shared.ensureRowChanged
import com.emm.justchill.core.database.shared.safeDbRead
import com.emm.justchill.core.database.shared.safeDbWrite
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.CategoryId
import kotlinx.coroutines.flow.Flow

class DefaultCategoryRepository(private val localDataSource: CategoryLocalDataSource) : CategoryRepository {

    override fun all(): Flow<List<Category>> = localDataSource.all().catchAsDomainException()

    override suspend fun create(categoryUpsert: CategoryUpsert): Unit = safeDbWrite {
        localDataSource.create(categoryUpsert)
    }

    override suspend fun update(categoryId: CategoryId, categoryUpdate: CategoryUpdate): Unit = safeDbWrite {
        ensureRowChanged(localDataSource.update(categoryId.value, categoryUpdate), entity = "Category")
    }

    override suspend fun delete(categoryId: CategoryId): Unit = safeDbWrite {
        localDataSource.softDelete(categoryId.value)
    }

    override suspend fun count(): Long = safeDbRead {
        localDataSource.countDefaults()
    }
}
