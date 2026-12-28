package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryOrder
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.category.SelectableCategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AddTransactionUiStateTest {

    private val today: LocalDate = LocalDate(2026, Month.AUGUST, 28)

    private val coffeeShop: Category =
        Category(CategoryId("coffee"), "Café", "coffee", "brown", CategoryType.Spend)

    private val loaded: AddTransactionUiState = AddTransactionUiState(
        today = today,
        typed = TypedAmount("18"),
        catalog = PadCatalog.Loaded(
            accounts = listOf(yape),
            lastUsedAccountId = null,
            categoryOrders = mapOf(
                CategoryType.Spend to CategoryOrder(
                    listOf(food, transport, coffeeShop),
                    lastSavedFirst = listOf(coffeeShop),
                ),
            ),
        ),
    )

    @Test
    fun `a search goes through the shared accent-free match`() {
        assertEquals(listOf("Café"), loaded.categoriesMatching("cafe ").map(SelectableCategory::name))
    }

    @Test
    fun `a new category takes the searched name with a capital`() {
        assertEquals("Mascotas", loaded.newCategoryFor(" mascotas ").name)
    }

    @Test
    fun `a name that is only part of another can be created`() {
        assertEquals("Com", loaded.newCategoryFor("com").name)
    }

    @Test
    fun `a name that already exists is not offered again`() {
        assertEquals("", loaded.newCategoryFor("cafe ").name)
    }

    @Test
    fun `a name with n is not the one stored with ñ`() {
        assertEquals("Cana", loadedWith("Caña").newCategoryFor("cana").name)
        assertEquals("", loadedWith("Caña").newCategoryFor("caña").name)
    }

    @Test
    fun `the name of what has no category is not offered`() {
        assertEquals("", loaded.newCategoryFor("sin categoria").name)
    }

    @Test
    fun `a new category for an income is an income`() {
        val income: AddTransactionUiState = loaded.copy(transactionType = TransactionType.Income)

        assertEquals(CategoryType.Income, income.newCategoryFor("").type)
    }

    @Test
    fun `a new category knows the amount it will save`() {
        assertEquals(Money(1_800L), loaded.newCategoryFor("").amountToSave)
    }

    @Test
    fun `a new category promises no save without an amount`() {
        assertNull(loaded.copy(typed = TypedAmount("0.")).newCategoryFor("").amountToSave)
    }

    @Test
    fun `the last chip is the last saved category that has none`() {
        assertEquals(listOf("Comida", "Café"), loaded.chips(2).map(SelectableCategory::name))
    }

    @Test
    fun `a type with no category has no chip`() {
        val income: AddTransactionUiState =
            loaded.copy(transactionType = TransactionType.Income)

        assertEquals(emptyList(), income.chips(5))
    }

    @Test
    fun `the prompt asks for the amount first`() {
        assertEquals(PadPrompt.AskAmount, loaded.copy(typed = TypedAmount("0.")).prompt)
        assertEquals(PadPrompt.AskCategory, loaded.prompt)
    }

    @Test
    fun `a failed save has nothing to say once the amount is deleted`() {
        val failed: AddTransactionUiState = loaded.copy(attempt = SaveAttempt.Failed)

        assertEquals(PadPrompt.SaveFailed, failed.prompt)
        assertEquals(PadPrompt.AskAmount, failed.copy(typed = TypedAmount()).prompt)
    }

    private fun loadedWith(name: String): AddTransactionUiState = loaded.copy(
        catalog = PadCatalog.Loaded(
            accounts = listOf(yape),
            lastUsedAccountId = null,
            categoryOrders = mapOf(
                CategoryType.Spend to CategoryOrder(listOf(food.copy(name = name)), lastSavedFirst = emptyList()),
            ),
        ),
    )
}
