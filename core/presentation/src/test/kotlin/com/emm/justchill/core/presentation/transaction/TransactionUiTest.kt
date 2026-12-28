package com.emm.justchill.core.presentation.transaction

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TransactionUiTest {

    private val spendCategory = Category(
        categoryId = CategoryId("cat-1"),
        name = "Supermercado",
        icon = "cart",
        color = "green",
        categoryType = CategoryType.Spend,
    )

    private fun row(
        description: String,
        category: Category? = spendCategory,
        type: TransactionType = TransactionType.Spend,
    ): TransactionUi = listOf(
        TransactionWithCategory(
            transactionId = TransactionId("tx-1"),
            type = type,
            amount = Money(4250L),
            description = description,
            occurredAt = LocalDateTime(2026, 8, 10, 14, 30),
            accountId = AccountId("acc-1"),
            accountName = "BCP",
            category = category,
        ),
    ).toUi().single()

    @Test
    fun `the category leads a row only when nothing was written`() {
        assertTrue(row("").categoryLeads)
        assertTrue(row("   ").categoryLeads)
        assertFalse(row("Compra de la semana").categoryLeads)
    }

    @Test
    fun `the title is the note and the category goes beside it`() {
        val row: TransactionUi = row(" Compra de la semana ")

        assertEquals("Compra de la semana" to "Supermercado", row.title to row.categoryUnlessTitle)
    }

    @Test
    fun `a category that leads is not said again`() {
        assertEquals("Supermercado" to null, row("  ").title to row("  ").categoryUnlessTitle)
    }

    @Test
    fun `a note that repeats the category is not said again`() {
        assertEquals("supermercado" to null, row("supermercado ").title to row("supermercado ").categoryUnlessTitle)
    }

    @Test
    fun `a movement whose category is gone is named Sin categoria`() {
        assertEquals("Sin categoría", row("", category = null).categoryName)
    }

    @Test
    fun `a row carries the colour its category stores and none when the category is gone`() {
        assertEquals("green", row("").categoryColorId)
        assertNull(row("", category = null).categoryColorId)
    }

    @Test
    fun `a row with a note speaks the note, the category and the signed amount`() {
        assertEquals(
            "Compra de la semana, Supermercado, Gasto −S/\u00A042.50",
            row("Compra de la semana").spokenSummary,
        )
    }

    @Test
    fun `a row without a note speaks its category once`() {
        assertEquals("Supermercado, Gasto −S/\u00A042.50", row("").spokenSummary)
    }

    @Test
    fun `an income is spoken as one`() {
        assertEquals("Supermercado, Ingreso +S/\u00A042.50", row("", type = TransactionType.Income).spokenSummary)
    }
}
