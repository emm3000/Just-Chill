package com.emm.justchill.core.database.transaction

import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.report.CategoryAmount
import com.emm.justchill.core.domain.report.MonthCategoryAmounts
import com.emm.justchill.core.domain.shared.MonthRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class TransactionStatsLocalDataSourceTest {

    private lateinit var driver: TransactionRecordingDriver
    private lateinit var localDataSource: TransactionStatsLocalDataSource

    private val months: List<MonthRange> = listOf(
        MonthRange("2026-06-01", "2026-07-01"),
        MonthRange("2026-07-01", "2026-08-01"),
        MonthRange("2026-08-01", "2026-09-01"),
    )

    @Before
    fun setUp() {
        driver = TransactionRecordingDriver(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY))
        JustChillDatabase.Schema.create(driver)
        localDataSource = TransactionStatsLocalDataSource(
            LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined),
        )
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `every month of a trend is read in one transaction, so no write lands between two bars`() = runTest {
        driver.readsIn.clear()

        localDataSource.monthlyAmountByCategoryForRanges(months)

        assertEquals(months.size, driver.readsIn.size)
        assertNotNull(driver.readsIn.distinct().single(), "the months were read outside a transaction")
    }

    @Test
    fun `each range answers at its own index, an empty month included`() = runTest {
        insertSpend(id = "june", amount = 100L, occurredAt = "2026-06-10T12:00:00")
        insertSpend(id = "august", amount = 300L, occurredAt = "2026-08-10T12:00:00")

        val totals: List<List<Long>> = localDataSource.monthlyAmountByCategoryForRanges(months)
            .map { month: MonthCategoryAmounts -> month.expense.map { spent: CategoryAmount -> spent.amount.cents } }

        assertEquals(listOf(listOf(100L), emptyList(), listOf(300L)), totals)
    }

    private fun insertSpend(id: String, amount: Long, occurredAt: String) {
        driver.execute(
            identifier = null,
            sql = "INSERT INTO transactions(transactionId, type, amount, description, occurredAt, accountId, " +
                "createdAt, updatedAt) VALUES ('$id', 'Spend', $amount, '', '$occurredAt', 'account-1', 1, 1)",
            parameters = 0,
        )
    }
}

private class TransactionRecordingDriver(private val delegate: SqlDriver) : SqlDriver by delegate {

    val readsIn: MutableList<Transacter.Transaction?> = mutableListOf()

    override fun <R> executeQuery(
        identifier: Int?,
        sql: String,
        mapper: (SqlCursor) -> QueryResult<R>,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<R> {
        readsIn += delegate.currentTransaction()
        return delegate.executeQuery(identifier, sql, mapper, parameters, binders)
    }
}
