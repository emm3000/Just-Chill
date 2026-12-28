package com.emm.justchill.core.database.category

import com.emm.justchill.core.database.shared.StoredLedger
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpdate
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
class CategoryEditTest {

    private val ledger: StoredLedger = StoredLedger()

    @Before
    fun saveTheLedger(): Unit = runBlocking { ledger.save() }

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `an edit saves the new name`() = runTest {
        assertEquals("Mercado", editedCategory().name)
    }

    @Test
    fun `an edit saves the new icon`() = runTest {
        assertEquals("groceries", editedCategory().icon)
    }

    @Test
    fun `an edit saves the new colour`() = runTest {
        assertEquals("green", editedCategory().color)
    }

    @Test
    fun `an edit leaves the type as it was`() = runTest {
        assertEquals(CategoryType.Spend, editedCategory().categoryType)
    }

    private suspend fun editedCategory(): Category {
        ledger.categories.update(ledger.category.categoryId, CategoryUpdate("Mercado", "groceries", "green"))
        return ledger.categories.all().first().single()
    }
}
