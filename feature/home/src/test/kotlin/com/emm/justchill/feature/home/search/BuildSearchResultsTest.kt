package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.FoundTransactions
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.feature.home.december
import com.emm.justchill.feature.home.income
import com.emm.justchill.feature.home.november
import com.emm.justchill.feature.home.october
import com.emm.justchill.feature.home.spend
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BuildSearchResultsTest {

    private val asked: TransactionFilter = TransactionFilter(query = "taxi")

    @Test
    fun `each month has the total of what was found in it`() {
        val results: SearchResults =
            resultsOf(taxi(december(27), 1_250L), taxi(december(22), 1_800L), taxi(november(6), 2_600L))

        assertEquals(
            listOf("Diciembre, 2 movimientos" to "S/\u00A030.50", "Noviembre, 1 movimiento" to "S/\u00A026.00"),
            results.months.map { month: FoundMonthUi -> month.title to month.totals.monthTotal },
        )
    }

    @Test
    fun `spending adds up apart from income`() {
        val totals: FoundTotals =
            resultsOf(spend(december(27), 1_250L), income(december(3), 320_000L), spend(november(6), 750L)).totals

        assertEquals(FoundTotals(count = 3, spend = Money(2_000L), income = Money(320_000L)), totals)
    }

    @Test
    fun `a month with both tells what was spent`() {
        val month: FoundMonthUi = resultsOf(spend(december(27), 1_250L), income(december(3), 320_000L)).months.single()

        assertEquals("S/\u00A012.50", month.totals.monthTotal)
    }

    @Test
    fun `a month where only income was found tells it with its sign`() {
        val month: FoundMonthUi = resultsOf(income(december(3), 320_000L)).months.single()

        assertEquals("+S/\u00A03,200.00", month.totals.monthTotal)
    }

    @Test
    fun `a month of another year says which`() {
        val month: FoundMonthUi = resultsOf(taxi(LocalDate(2025, Month.NOVEMBER, 6), 100L)).months.single()

        assertEquals("Noviembre 2025, 1 movimiento", month.title)
    }

    @Test
    fun `the month where the count stops says that it counts the newest`() {
        val results: SearchResults =
            resultsOf(
                taxi(december(5), 100L),
                taxi(november(20), 200L),
                taxi(november(12), 300L),
                leftOut = november(5),
            )

        assertEquals(
            listOf("Diciembre, 1 movimiento", "Noviembre, los 2 más recientes"),
            results.months.map(FoundMonthUi::title),
        )
        assertTrue(results.isSomethingLeftOut)
    }

    @Test
    fun `the month where the count stops may count one alone`() {
        val results: SearchResults = resultsOf(taxi(november(12), 300L), leftOut = november(5))

        assertEquals("Noviembre, el más reciente", results.months.single().title)
    }

    @Test
    fun `a month found whole does not say that it counts the newest`() {
        val results: SearchResults = resultsOf(taxi(november(12), 300L), leftOut = october(31))

        assertEquals("Noviembre, 1 movimiento", results.months.single().title)
    }

    @Test
    fun `nothing left out is not told`() {
        assertFalse(resultsOf(taxi(november(12), 300L)).isSomethingLeftOut)
    }

    @Test
    fun `a movement says its day with its category`() {
        assertEquals("Martes 22\u00A0· Transporte\u00A0· Efectivo", detailOf(asked))
    }

    @Test
    fun `the only category chosen is not repeated in each movement`() {
        assertEquals(
            "Martes 22\u00A0· Efectivo",
            detailOf(asked.copy(categoryIds = setOf(CategoryId("car")))),
        )
    }

    @Test
    fun `the category is told when several were chosen`() {
        assertEquals(
            "Martes 22\u00A0· Transporte\u00A0· Efectivo",
            detailOf(asked.copy(categoryIds = setOf(CategoryId("car"), CategoryId("food")))),
        )
    }

    private fun detailOf(filter: TransactionFilter): String? = buildSearchResults(
        asked = filter,
        found = FoundTransactions(newest = listOf(taxi(december(22), 1_800L)), newestLeftOutOn = null),
        today = december(27),
    ).months.single().transactions.single().detail

    private fun resultsOf(vararg found: TransactionWithCategory, leftOut: LocalDate? = null): SearchResults =
        buildSearchResults(
            asked = asked,
            found = FoundTransactions(newest = found.toList(), newestLeftOutOn = leftOut),
            today = december(27),
        )
}
