package com.emm.justchill.core.database.category

import com.emm.justchill.core.database.Categories
import com.emm.justchill.core.domain.category.CategoryType
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CategoryMapperTest {

    @Test
    fun `asExternalModelOrNull - valid Income type returns Category`() {
        val row = categoryRow("cat-1", "Income")
        val result = row.asExternalModelOrNull()
        assertNotNull(result)
        assertEquals(CategoryType.Income, result.categoryType)
        assertEquals("cat-1", result.categoryId.value)
    }

    @Test
    fun `asExternalModelOrNull - valid Spend type returns Category`() {
        val row = categoryRow("cat-1", "Spend")
        val result = row.asExternalModelOrNull()
        assertNotNull(result)
        assertEquals(CategoryType.Spend, result.categoryType)
    }

    @Test
    fun `asExternalModelOrNull - unknown type INCOME returns null`() {
        assertNull(categoryRow("cat-1", "INCOME").asExternalModelOrNull())
    }

    @Test
    fun `asExternalModelOrNull - unknown type lowercase income returns null`() {
        assertNull(categoryRow("cat-1", "income").asExternalModelOrNull())
    }

    @Test
    fun `asExternalModelOrNull - completely unknown type returns null`() {
        assertNull(categoryRow("cat-1", "Budget").asExternalModelOrNull())
    }

    @Test
    fun `list asExternalModel - unknown categoryType rows are skipped`() {
        val rows = listOf(
            categoryRow("cat-good-1", "Income"),
            categoryRow("cat-bad", "INCOME"),
            categoryRow("cat-good-2", "Spend"),
        )
        val result = rows.asExternalModel()
        assertEquals(2, result.size)
        assertEquals("cat-good-1", result[0].categoryId.value)
        assertEquals("cat-good-2", result[1].categoryId.value)
    }

    @Test
    fun `list asExternalModel - all-bad list returns empty list`() {
        val rows = listOf(
            categoryRow("cat-1", "INCOME"),
            categoryRow("cat-2", "SPEND"),
        )
        assertEquals(emptyList(), rows.asExternalModel())
    }

    private fun categoryRow(id: String, type: String) = Categories(
        categoryId = id,
        name = "Test",
        icon = "icon",
        color = "#000000",
        categoryType = type,
        isDefault = false,
        updatedAt = 0L,
        createdAt = 0L,
        userId = null,
        deletedAt = null,
        syncState = "Pending",
    )
}
