package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.FoundTransactions
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.minus
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FindNewestTransactionsTest {

    private val newestDay: LocalDate = LocalDate(2026, Month.DECEMBER, 27)
    private lateinit var fixture: TransactionSearchFixture
    private lateinit var repository: DefaultTransactionSearchRepository

    @Before
    fun setUp() {
        fixture = TransactionSearchFixture()
        repository = DefaultTransactionSearchRepository(fixture.dataSource)
    }

    @After
    fun tearDown() {
        fixture.close()
    }

    @Test
    fun `two hundred matches leave none out`() = runTest {
        insertOnePerDay(200)

        val found: FoundTransactions = find(TransactionFilter(query = "taxi"))

        assertEquals(200, found.newest.size)
        assertNull(found.newestLeftOutOn)
    }

    @Test
    fun `the match after two hundred is left out with its day`() = runTest {
        insertOnePerDay(201)

        val found: FoundTransactions = find(TransactionFilter(query = "taxi"))

        assertEquals(200, found.newest.size)
        assertEquals(daysBefore(200), found.newestLeftOutOn)
    }

    @Test
    fun `an older movement that does not match is not left out`() = runTest {
        insertOnePerDay(200)
        insert(id = "older", note = "menu", day = daysBefore(300))

        assertNull(find(TransactionFilter(query = "taxi")).newestLeftOutOn)
    }

    @Test
    fun `any of the categories is found`() = runTest {
        listOf("food", "car", "home").forEach { category: String ->
            fixture.insertCategory(category)
            insert(id = category, note = "", day = newestDay, categoryId = category)
        }

        val found: FoundTransactions =
            find(TransactionFilter(categoryIds = setOf(CategoryId("food"), CategoryId("car"))))

        assertEquals(setOf("food", "car"), found.ids())
    }

    @Test
    fun `equal ends find the movements of that amount`() = runTest {
        listOf(1_049L, 1_050L, 1_051L).forEach { cents: Long ->
            insert(id = "$cents", note = "", day = newestDay, amount = cents)
        }

        val found: FoundTransactions =
            find(TransactionFilter(minAmount = Money(1_050L), maxAmount = Money(1_050L)))

        assertEquals(setOf("1050"), found.ids())
    }

    private suspend fun find(filter: TransactionFilter): FoundTransactions = repository.observe(filter).first()

    private fun FoundTransactions.ids(): Set<String> =
        newest.map { row: TransactionWithCategory -> row.transactionId.value }.toSet()

    private fun insertOnePerDay(count: Int) {
        repeat(count) { index: Int -> insert(id = "taxi-$index", note = "taxi", day = daysBefore(index)) }
    }

    private fun insert(id: String, note: String, day: LocalDate, amount: Long = 100L, categoryId: String? = null) {
        fixture.insertTransaction(
            id = id,
            description = note,
            occurredAt = "${day}T12:00:00",
            amount = amount,
            categoryId = categoryId,
        )
    }

    private fun daysBefore(days: Int): LocalDate = newestDay.minus(days, DateTimeUnit.DAY)
}
