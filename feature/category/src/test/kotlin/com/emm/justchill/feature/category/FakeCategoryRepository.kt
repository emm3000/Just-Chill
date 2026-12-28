package com.emm.justchill.feature.category

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

internal class FakeCategoryRepository(vararg stored: Category) : CategoryRepository {

    val ledger: MutableStateFlow<List<Category>> = MutableStateFlow(stored.toList())
    val created: MutableList<CategoryUpsert> = mutableListOf()
    val updates: MutableList<CategoryUpdate> = mutableListOf()
    val deleted: MutableList<CategoryId> = mutableListOf()
    var isReadable: Boolean = true
    var isWritable: Boolean = true
    var writeGate: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    override fun all(): Flow<List<Category>> = flow {
        if (!isReadable) throw DomainException.DatabaseReadError(IllegalStateException("disk I/O error"))
        emitAll(ledger)
    }

    override suspend fun create(categoryUpsert: CategoryUpsert) {
        created += categoryUpsert
        write()
    }

    override suspend fun count(): Long = ledger.value.size.toLong()

    override suspend fun update(categoryId: CategoryId, categoryUpdate: CategoryUpdate) {
        updates += categoryUpdate
        write()
        ledger.value = ledger.value.map { category: Category ->
            if (category.categoryId == categoryId) category.with(categoryUpdate) else category
        }
    }

    override suspend fun delete(categoryId: CategoryId) {
        deleted += categoryId
        write()
        ledger.value = ledger.value.filterNot { category: Category -> category.categoryId == categoryId }
    }

    private suspend fun write() {
        writeGate.await()
        if (!isWritable) throw DomainException.DatabaseError(IllegalStateException("disk full"))
    }

    private fun Category.with(update: CategoryUpdate): Category =
        copy(name = update.name, icon = update.icon, color = update.color)
}
