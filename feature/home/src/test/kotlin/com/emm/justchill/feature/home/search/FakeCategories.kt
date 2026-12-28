package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.testing.failedRead
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest

internal class FakeCategories(vararg categories: Category) : CategoryRepository {

    val stored: MutableStateFlow<List<Category>> = MutableStateFlow(categories.toList())
    val isReadable: MutableStateFlow<Boolean> = MutableStateFlow(true)

    override fun all(): Flow<List<Category>> =
        isReadable.flatMapLatest { canRead: Boolean -> if (canRead) stored else failedRead() }

    override suspend fun create(categoryUpsert: CategoryUpsert): Unit = notNeeded()

    override suspend fun count(): Long = notNeeded()

    override suspend fun update(categoryId: CategoryId, categoryUpdate: CategoryUpdate): Unit = notNeeded()

    override suspend fun delete(categoryId: CategoryId): Unit = notNeeded()

    private fun notNeeded(): Nothing = error("The search never asks for this")
}
