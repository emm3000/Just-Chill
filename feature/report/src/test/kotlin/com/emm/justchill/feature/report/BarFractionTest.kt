package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.transaction.TransactionType
import kotlin.test.Test
import kotlin.test.assertEquals

class BarFractionTest {

    private val months: List<MonthlyBarItem> = listOf(
        month(incomeAmount = 400_00L, expenseAmount = 100_00L),
        month(incomeAmount = 200_00L, expenseAmount = 50_00L),
    )

    @Test
    fun `a month's bar scales against the tallest month of its own type`() {
        assertEquals(listOf(1f, 0.5f), months.barFractions(TransactionType.Spend))
    }

    @Test
    fun `a window with no amounts draws no bar`() {
        val emptyMonth: MonthlyBarItem = month(incomeAmount = 0L, expenseAmount = 0L)

        assertEquals(listOf(0f), listOf(emptyMonth).barFractions(TransactionType.Spend))
    }

    private fun month(incomeAmount: Long, expenseAmount: Long): MonthlyBarItem = MonthlyBarItem(
        monthName = "Noviembre",
        monthShortLabel = "Nov",
        isCurrentMonth = false,
        incomeAmount = incomeAmount,
        expenseAmount = expenseAmount,
        incomeFormatted = "",
        expenseFormatted = "",
    )
}
