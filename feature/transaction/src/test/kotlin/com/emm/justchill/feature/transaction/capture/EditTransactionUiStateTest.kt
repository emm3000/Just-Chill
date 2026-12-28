package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.date.dateShortcutsOf
import com.emm.justchill.core.presentation.transaction.Catalog
import com.emm.justchill.feature.transaction.split.SplitOffer
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class EditTransactionUiStateTest {

    @Test
    fun `the shortcuts and the category sections come from the shared rules`() {
        val state: EditTransactionUiState = stateWithFrequent(listOf("coffee", "market"))

        assertEquals(dateShortcutsOf(state.today), state.dateShortcuts)
        assertEquals(listOf(coffee, market), state.frequentCategories)
        assertEquals(listOf(taxi), state.otherCategories)
    }

    @Test
    fun `a search goes through the shared accent-free match`() {
        val state: EditTransactionUiState = stateWithFrequent(emptyList())

        assertEquals(listOf(coffee), state.categoriesMatching("cafe "))
    }

    @Test
    fun `the note is the description the state carries`() {
        val state: EditTransactionUiState = stateWithFrequent(emptyList()).copy(description = "Mercado del lunes")

        assertEquals("Mercado del lunes", state.note)
    }

    @Test
    fun `an account the catalog cannot resolve keeps save disabled`() {
        val day = LocalDate(2026, Month.AUGUST, 10)
        val stored = Transaction(
            transactionId = TransactionId("tx-1"),
            type = TransactionType.Spend,
            amount = Money(8_000L),
            description = "",
            occurredAt = LocalDateTime(day, LocalTime(9, 15)),
            accountId = AccountId("deleted"),
            categoryId = null,
        )
        val state: EditTransactionUiState = stateWithFrequent(emptyList())
            .copy(original = stored, amount = "8000", accountId = stored.accountId)

        assertFalse(state.isEnabled)
    }

    @Test
    fun `a saved spend with nothing changed offers the split`() {
        assertEquals(SplitOffer.Ready, stateOf(TransactionType.Spend).splitOffer)
    }

    @Test
    fun `an income never offers the split`() {
        assertEquals(SplitOffer.None, stateOf(TransactionType.Income).splitOffer)
    }

    @Test
    fun `every unsaved change holds the split until it is saved`() {
        val saved: EditTransactionUiState = stateOf(TransactionType.Spend)
        val changes: List<EditTransactionUiState> = listOf(
            saved.copy(amount = "9000"),
            saved.copy(description = "Cena"),
            saved.copy(date = saved.today),
            saved.copy(transactionType = TransactionType.Income),
            saved.copy(categoryId = taxi.categoryId),
        )

        changes.forEach { changed: EditTransactionUiState ->
            assertEquals(SplitOffer.AfterSaving, changed.splitOffer, "$changed")
        }
    }

    @Test
    fun `the split waits for the catalog instead of asking to save`() {
        assertEquals(SplitOffer.None, stateOf(TransactionType.Spend).copy(catalog = Catalog.Loading).splitOffer)
    }

    private fun stateOf(type: TransactionType): EditTransactionUiState {
        val account: Account = Account(AccountId("yape"), "Yape")
        val stored: Transaction = Transaction(
            transactionId = TransactionId("tx-1"),
            type = type,
            amount = Money(8_000L),
            description = "Almuerzo",
            occurredAt = LocalDateTime(2026, Month.AUGUST, 10, 9, 15),
            accountId = account.accountId,
            categoryId = null,
        )
        return EditTransactionUiState(
            date = stored.occurredAt.date,
            today = LocalDate(2026, Month.AUGUST, 28),
            original = stored,
            amount = "8000",
            description = stored.description,
            transactionType = type,
            catalog = Catalog.Loaded(
                accounts = listOf(account),
                categories = mapOf(CategoryType.Spend to listOf(market, taxi, coffee)),
            ),
            accountId = account.accountId,
        )
    }

    private fun stateWithFrequent(categoryIds: List<String>): EditTransactionUiState = EditTransactionUiState(
        date = LocalDate(2026, Month.AUGUST, 10),
        today = LocalDate(2026, Month.AUGUST, 28),
        catalog = Catalog.Loaded(
            accounts = emptyList(),
            categories = mapOf(CategoryType.Spend to listOf(market, taxi, coffee)),
        ),
        frequentCategoryIds = categoryIds,
    )
}
