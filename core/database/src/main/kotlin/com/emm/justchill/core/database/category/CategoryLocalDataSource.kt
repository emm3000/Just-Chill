package com.emm.justchill.core.database.category

import app.cash.sqldelight.Query
import com.emm.justchill.core.database.Categories
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.CategoryUpsert
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock

class CategoryLocalDataSource(private val ledger: LedgerDatabase, private val clock: Clock) {

    fun all(): Flow<List<Category>> = ledger.observe({ categoriesQueries.all() }) { rows: Query<Categories> ->
        rows.executeAsList().asEntity().asExternalModel()
    }

    suspend fun countDefaults(): Long = ledger.onIo {
        categoriesQueries.countDefaultCategories().executeAsOne()
    }

    suspend fun create(categoryUpsert: CategoryUpsert) = ledger.onIo {
        val now = clock.nowMillis()
        categoriesQueries.insert(
            categoryId = categoryUpsert.categoryId.value,
            name = categoryUpsert.name,
            icon = categoryUpsert.icon,
            color = categoryUpsert.color,
            categoryType = categoryUpsert.categoryType.name,
            isDefault = false,
            createdAt = now,
            updatedAt = now,
        )
    }

    suspend fun update(categoryId: String, categoryUpdate: CategoryUpdate): Long = ledger.onIo {
        categoriesQueries.updateValues(
            name = categoryUpdate.name,
            icon = categoryUpdate.icon,
            color = categoryUpdate.color,
            categoryId = categoryId,
            updatedAt = clock.nowMillis(),
        ).value
    }

    suspend fun softDelete(categoryId: String) = ledger.onIo {
        val now = clock.nowMillis()
        categoriesQueries.softDelete(deletedAt = now, updatedAt = now, categoryId = categoryId)
    }
}
