package com.emm.justchill.core.database.transaction

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.MonthLedger
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val PLAN_DETAIL_COLUMN: Int = 3
private const val LONGEST_READ_MILLIS: Long = 5_000L
private const val POLL_MILLIS: Long = 5L

class MonthLedgerQueryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: JustChillDatabase
    private lateinit var repository: DefaultMonthLedgerRepository

    private val january: YearMonth = YearMonth(2027, Month.JANUARY)

    @Before
    fun openTheLedger() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        JustChillDatabase.Schema.create(driver)
        database = JustChillDatabase(driver)
        repository = DefaultMonthLedgerRepository(
            MonthLedgerLocalDataSource(LedgerDatabase(database, Dispatchers.Unconfined)),
        )
        exec("INSERT INTO accounts(accountId, name, updatedAt, createdAt) VALUES ('cash', 'Efectivo', 1, 1)")
    }

    @After
    fun closeTheLedger() {
        driver.close()
    }

    @Test
    fun `a ledger with no movement is empty`() = runTest {
        assertEquals(MonthLedger.Empty, repository.observe(january).first())
    }

    @Test
    fun `a ledger whose movements were all deleted is empty`() = runTest {
        insert("deleted", "2027-01-10T12:00:00", deletedAt = 5L)

        assertEquals(MonthLedger.Empty, repository.observe(january).first())
    }

    @Test
    fun `the month comes with the month before it`() = runTest {
        insert("november", "2026-11-30T23:59:59")
        insert("first-second", "2026-12-01T00:00:00")
        insert("last-second", "2027-01-31T23:59:59")
        insert("february", "2027-02-01T00:00:00")

        assertEquals(listOf("last-second", "first-second"), ledger().ids())
    }

    @Test
    fun `the first and the last day are those of the whole ledger`() = runTest {
        insert("oldest", "2024-02-29T08:00:00")
        insert("newest", "2027-06-03T08:00:00")

        val ledger: MonthLedger.Noted = ledger()

        assertEquals(LocalDate(2024, Month.FEBRUARY, 29), ledger.firstDay)
        assertEquals(LocalDate(2027, Month.JUNE, 3), ledger.lastDay)
        assertEquals(emptyList(), ledger.monthAndMonthBefore)
    }

    @Test
    fun `a deleted movement is neither the first nor the last`() = runTest {
        insert("deleted-first", "2024-02-29T08:00:00", deletedAt = 5L)
        insert("live", "2027-01-10T12:00:00")
        insert("deleted-last", "2027-06-03T08:00:00", deletedAt = 5L)

        assertEquals(LocalDate(2027, Month.JANUARY, 10) to LocalDate(2027, Month.JANUARY, 10), ledger().ends())
    }

    @Test
    fun `a movement of an unknown type is neither the first nor the last`() = runTest {
        insert("unknown-first", "2024-02-29T08:00:00", type = "Transfer")
        insert("live", "2027-01-10T12:00:00")
        insert("unknown-last", "2027-06-03T08:00:00", type = "Transfer")

        assertEquals(LocalDate(2027, Month.JANUARY, 10) to LocalDate(2027, Month.JANUARY, 10), ledger().ends())
    }

    @Test
    fun `a write outside the two months still moves the first day`() = runTest {
        insert("live", "2027-01-10T12:00:00")
        val firstDays: MutableList<LocalDate> = mutableListOf()
        val reading: Job = backgroundScope.launch {
            repository.observe(january).collect { ledger -> firstDays += assertIs<MonthLedger.Noted>(ledger).firstDay }
        }
        waitUntil { firstDays.size == 1 }

        saveSpend("older", "2024-02-29T08:00:00")
        waitUntil { firstDays.size == 2 }

        assertEquals(listOf(LocalDate(2027, Month.JANUARY, 10), LocalDate(2024, Month.FEBRUARY, 29)), firstDays)
        reading.cancel()
    }

    @Test
    fun `every query of the read goes through the index of the dates`() = runTest {
        val recorder = RecordingDriver(driver)
        val ledger = LedgerDatabase(JustChillDatabase(recorder), Dispatchers.Unconfined)
        DefaultMonthLedgerRepository(MonthLedgerLocalDataSource(ledger)).observe(january).first()

        val plans: List<String> = recorder.queries.map(::planOfTransactions)

        assertEquals(3, plans.size)
        plans.forEach { plan: String -> assertTrue("USING INDEX transactions_occurred_idx" in plan, plan) }
        assertEquals(1, plans.count { plan: String -> plan.startsWith("SEARCH") })
    }

    private suspend fun ledger(): MonthLedger.Noted = assertIs(repository.observe(january).first())

    private fun MonthLedger.Noted.ids(): List<String> =
        monthAndMonthBefore.map { transaction: TransactionWithCategory -> transaction.transactionId.value }

    private fun MonthLedger.Noted.ends(): Pair<LocalDate, LocalDate> = firstDay to lastDay

    private suspend fun waitUntil(condition: () -> Boolean): Unit = withContext(Dispatchers.Default) {
        withTimeout(LONGEST_READ_MILLIS) { while (!condition()) delay(POLL_MILLIS) }
    }

    private fun planOfTransactions(sql: String): String = driver.executeQuery(
        identifier = null,
        sql = "EXPLAIN QUERY PLAN $sql",
        mapper = { cursor: SqlCursor ->
            val steps: MutableList<String> = mutableListOf()
            while (cursor.next().value) steps += cursor.getString(PLAN_DETAIL_COLUMN).orEmpty()
            QueryResult.Value(steps.first())
        },
        parameters = 0,
    ).value

    private fun saveSpend(id: String, occurredAt: String) {
        database.transactionsQueries.insert(id, "Spend", 100L, "", occurredAt, null, "cash", 1L, 1L)
    }

    private fun insert(id: String, occurredAt: String, type: String = "Spend", deletedAt: Long? = null) {
        exec(
            "INSERT INTO transactions(transactionId, type, amount, occurredAt, accountId, createdAt, updatedAt, " +
                "deletedAt) VALUES ('$id', '$type', 100, '$occurredAt', 'cash', 1, 1, ${deletedAt ?: "NULL"})",
        )
    }

    private fun exec(sql: String) {
        driver.execute(identifier = null, sql = sql, parameters = 0)
    }
}

private class RecordingDriver(private val driver: SqlDriver) : SqlDriver by driver {

    val queries: MutableList<String> = mutableListOf()

    override fun <R> executeQuery(
        identifier: Int?,
        sql: String,
        mapper: (SqlCursor) -> QueryResult<R>,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<R> {
        queries += sql
        return driver.executeQuery(identifier, sql, mapper, parameters, binders)
    }
}
