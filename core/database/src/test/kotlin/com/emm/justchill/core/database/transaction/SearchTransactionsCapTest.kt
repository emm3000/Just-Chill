package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SearchTransactionsCapTest {

    private lateinit var fixture: TransactionSearchFixture

    @Before
    fun setUp() {
        fixture = TransactionSearchFixture()
    }

    @After
    fun tearDown() {
        fixture.close()
    }

    @Test
    fun `search returns at most 200 rows even when more match`() = runTest {
        repeat(205) { index ->
            insert(id = "t-$index", description = "pollo a la brasa $index", minutesFromStart = index)
        }

        val results: List<TransactionWithCategory> = search()

        assertEquals(200, results.size)
    }

    @Test
    fun `the cap keeps the newest matches`() = runTest {
        repeat(205) { index ->
            insert(id = "t-$index", description = "pollo a la brasa $index", minutesFromStart = index)
        }

        val results: List<TransactionWithCategory> = search()

        assertEquals(200, results.size)
        assertTrue(results.none { it.occurredAt < LocalDateTime(2026, Month.AUGUST, 1, 0, 5) })
        assertTrue(
            results.any { it.occurredAt == LocalDateTime(2026, Month.AUGUST, 4, 0, 24) },
            "the newest row must survive",
        )
    }

    @Test
    fun `fewer matches than the cap come back complete`() = runTest {
        repeat(3) { index ->
            insert(id = "t-$index", description = "pollo a la brasa $index", minutesFromStart = index)
        }

        val results: List<TransactionWithCategory> = search()

        assertEquals(3, results.size)
    }

    @Test
    fun `a match older than 200 rows that do not match comes back`() = runTest {
        insert(id = "t-oldest", description = "pollo a la brasa", minutesFromStart = 0)
        repeat(205) { index: Int ->
            insert(id = "t-$index", description = "taxi", minutesFromStart = index + 1)
        }

        val results: List<TransactionWithCategory> = search()

        assertEquals(listOf("t-oldest"), results.map { it.transactionId.value })
    }

    private suspend fun search(): List<TransactionWithCategory> = fixture.dataSource.searchTransactions(
        query = "pollo",
        categoryIds = emptySet(),
        minAmountCents = null,
        maxAmountCents = null,
    ).first()

    private fun insert(id: String, description: String, minutesFromStart: Int) {
        val occurredAt: String =
            "2026-08-%02dT00:%02d:00".format(Locale.ROOT, 1 + minutesFromStart / 60, minutesFromStart % 60)
        fixture.insertTransaction(id = id, description = description, occurredAt = occurredAt)
    }
}
