package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.category.CategoryIcon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DayTransactionUiTest {

    private val lunch: TransactionWithCategory = spend(december(27), 1_800L).copy(description = "Almuerzo")

    @Test
    fun `the note leads over the category with its account`() {
        val row: DayTransactionUi = lunch.toDayTransactionUi()

        assertEquals("Almuerzo" to "Comida\u00A0· Efectivo", row.title to row.detail)
    }

    @Test
    fun `the category leads when there is no note`() {
        val row: DayTransactionUi = lunch.copy(description = " ").toDayTransactionUi()

        assertEquals("Comida" to "Efectivo", row.title to row.detail)
    }

    @Test
    fun `a note that repeats the category is said once`() {
        val row: DayTransactionUi = lunch.copy(description = "comida ").toDayTransactionUi()

        assertEquals("comida" to "Efectivo", row.title to row.detail)
    }

    @Test
    fun `a movement whose category was deleted says it has none`() {
        val row: DayTransactionUi = lunch.copy(category = null).toDayTransactionUi()

        assertEquals("Almuerzo" to "Sin categoría\u00A0· Efectivo", row.title to row.detail)
    }

    @Test
    fun `a movement whose category was deleted is not drawn as food`() {
        val row: DayTransactionUi = lunch.copy(category = null).toDayTransactionUi()

        assertEquals(CategoryIcon.Wallet to null, row.icon to row.colorId)
    }

    @Test
    fun `a movement with neither note nor category still has a title`() {
        val row: DayTransactionUi = lunch.copy(description = "", category = null).toDayTransactionUi()

        assertEquals("Sin categoría" to "Efectivo", row.title to row.detail)
    }

    @Test
    fun `an account without a name leaves no loose dot`() {
        assertEquals("Comida", lunch.copy(accountName = "").toDayTransactionUi().detail)
    }

    @Test
    fun `a row with nothing to add has no second line`() {
        assertNull(lunch.copy(description = "", accountName = "").toDayTransactionUi().detail)
    }

    @Test
    fun `the category gives its drawing`() {
        val row: DayTransactionUi = lunch.toDayTransactionUi()

        assertEquals(CategoryIcon.Food to "orange", row.icon to row.colorId)
    }

    @Test
    fun `what was spent has no sign`() {
        assertEquals("S/\u00A018.00", lunch.toDayTransactionUi().amountText)
    }

    @Test
    fun `what came in has a plus`() {
        assertEquals("+S/\u00A03,200.00", income(december(27), 320_000L).toDayTransactionUi().amountText)
    }

    @Test
    fun `what came in is said in words`() {
        assertEquals("Ingreso S/\u00A03,200.00", income(december(27), 320_000L).toDayTransactionUi().spokenAmount)
    }
}
