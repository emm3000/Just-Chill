package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.shared.StoredLedger
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class CategoryOfAMovementTest {

    private val ledger: StoredLedger = StoredLedger()

    @Before
    fun saveTheLedger(): Unit = runBlocking { ledger.save() }

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `a movement of a month arrives with its category`() = runTest {
        assertEquals(listOf<CategoryId?>(ledger.category.categoryId), categoriesOfDecember())
    }

    @Test
    fun `a movement whose category was deleted still arrives, without one`() = runTest {
        ledger.categories.delete(ledger.category.categoryId)

        assertEquals(listOf<CategoryId?>(null), categoriesOfDecember())
    }

    @Test
    fun `a movement saved with no category still arrives`() = runTest {
        ledger.transactions.update(ledger.lunchId, ledger.lunch.copy(categoryId = null))

        assertEquals(listOf<CategoryId?>(null), categoriesOfDecember())
    }

    private suspend fun categoriesOfDecember(): List<CategoryId?> = ledger.transactions
        .fetchAllWithCategoryInRange("2026-12-01", "2027-01-01")
        .first()
        .map { movement: TransactionWithCategory -> movement.category?.categoryId }
}
