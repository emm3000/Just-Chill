package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.MonthlyStats
import com.emm.justchill.core.database.TopUsedCombos
import com.emm.justchill.core.domain.report.MonthCategoryAmounts
import com.emm.justchill.core.domain.report.MonthlySectionStats
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.FrequentCombo
import com.emm.justchill.core.domain.transaction.TransactionType
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TransactionReportMappersTest {

    @Test
    fun `topUsedCombos - skips combo with unknown type and returns only valid combos`() {
        val rows: List<TopUsedCombos> = listOf(
            TopUsedCombos(accountId = "acc-1", categoryId = "cat-1", type = "Income"),
            TopUsedCombos(accountId = "acc-2", categoryId = "cat-2", type = "INCOME"),
            TopUsedCombos(accountId = "acc-3", categoryId = "cat-3", type = "Spend"),
        )

        val result: List<FrequentCombo> = rows.mapNotNull(TopUsedCombos::toDomainOrNull)

        assertEquals(2, result.size)
        assertEquals("acc-1", result[0].accountId.value)
        assertEquals("acc-3", result[1].accountId.value)
    }

    @Test
    fun `topUsedCombos - all unknown types returns empty list`() {
        val rows: List<TopUsedCombos> = listOf(
            TopUsedCombos(accountId = "acc-1", categoryId = "cat-1", type = "INCOME"),
            TopUsedCombos(accountId = "acc-2", categoryId = "cat-2", type = "Transfer"),
        )

        val result: List<FrequentCombo> = rows.mapNotNull(TopUsedCombos::toDomainOrNull)

        assertEquals(emptyList(), result)
    }

    @Test
    fun `topUsedCombos - all valid types returns all combos`() {
        val rows: List<TopUsedCombos> = listOf(
            TopUsedCombos(accountId = "acc-1", categoryId = "cat-1", type = "Income"),
            TopUsedCombos(accountId = "acc-2", categoryId = "cat-2", type = "Spend"),
        )

        val result: List<FrequentCombo> = rows.mapNotNull(TopUsedCombos::toDomainOrNull)

        assertEquals(2, result.size)
        assertEquals(TransactionType.Income, result[0].type)
        assertEquals(TransactionType.Spend, result[1].type)
    }

    @Test
    fun `toMonthCategoryAmounts - splits one month's rows into income and expense`() {
        val month: MonthCategoryAmounts = listOf(
            row(type = "Spend", categoryId = "cat-1", amount = 1_500),
            row(type = "Income", categoryId = "cat-2", amount = 4_000),
            row(type = "Spend", categoryId = null, amount = 500),
        ).toMonthCategoryAmounts()
        assertEquals(listOf(Money(4_000L)), month.income.map { it.amount })
        assertEquals(listOf(Money(1_500L), Money(500L)), month.expense.map { it.amount })
        assertEquals(CategoryId("cat-1"), month.expense.first().categoryId)
        assertNull(month.expense.last().categoryId)
    }

    @Test
    fun `toMonthCategoryAmounts - drops rows whose type the app cannot read`() {
        val month: MonthCategoryAmounts = listOf(
            row(type = "Spend", categoryId = "cat-1", amount = 1_000),
            row(type = "Transfer", categoryId = "cat-2", amount = 9_000),
            row(type = "INCOME", categoryId = "cat-3", amount = 8_000),
        ).toMonthCategoryAmounts()

        assertEquals(Money(1_000L), month.expense.single().amount)
        assertEquals(emptyList(), month.income)
    }

    @Test
    fun `monthlyStats - the average is the total over the movements, cents cut`() {
        val stats: MonthlySectionStats = MonthlyStats(movementCount = 3L, totalAmount = 200L).toDomain()

        assertEquals(Money(66L), stats.averageAmount)
    }

    @Test
    fun `monthlyStats - a month with no movements has a zero average`() {
        val stats: MonthlySectionStats = MonthlyStats(movementCount = 0L, totalAmount = 0L).toDomain()

        assertEquals(Money.Zero, stats.averageAmount)
    }

    @Test
    fun `monthlyStats - counts the movements the query counted`() {
        val stats: MonthlySectionStats = MonthlyStats(movementCount = 3L, totalAmount = 200L).toDomain()

        assertEquals(3, stats.movementCount)
    }

    private fun row(type: String, categoryId: String?, amount: Long) = MonthlyAmountByTypeEntity(
        type = type,
        categoryId = categoryId,
        categoryName = categoryId?.let { "Cat $it" },
        categoryColor = categoryId?.let { "blue" },
        totalAmount = amount,
    )
}
