package com.emm.justchill.core.ledger

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.inMemorySqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LedgerWritesTest {

    private lateinit var driver: SqlDriver
    private lateinit var db: JustChillDatabase
    private lateinit var writes: LedgerWrites

    @Before
    fun setUp() {
        driver = inMemorySqliteDriver()
        JustChillDatabase.Schema.create(driver)
        db = JustChillDatabase(driver)
        writes = LedgerWrites(driver)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `every table of the ledger counts`() {
        val tables: List<String> = tablesOfTheSchema()
        assertTrue(tables.contains("transactions"))

        tables.forEachIndexed { index: Int, table: String ->
            driver.notifyListeners(table)
            assertEquals(index + 1L, writes.count.value, table)
        }
    }

    @Test
    fun `a write has counted by the time it returns`() {
        writeAnAmount()

        assertEquals(1L, writes.count.value)
    }

    @Test
    fun `a write that was rolled back does not count`() {
        db.transaction {
            writeAnAmount()
            rollback()
        }
        assertEquals(0L, writes.count.value)

        db.transaction { writeAnAmount() }

        assertEquals(1L, writes.count.value)
    }

    @Test
    fun `a write asked not to count does not, on whatever thread it lands`() = runTest {
        writes.withoutCounting { withContext(Dispatchers.IO) { writeAnAmount() } }
        assertEquals(0L, writes.count.value)

        withContext(Dispatchers.IO) { writeAnAmount() }

        assertEquals(1L, writes.count.value)
    }

    private fun writeAnAmount() {
        db.transactionsQueries.updateAmount(amount = 1_800L, updatedAt = 1L, transactionId = "t-1")
    }

    private fun tablesOfTheSchema(): List<String> = driver.executeQuery(
        identifier = null,
        sql = "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'",
        mapper = { cursor ->
            val names: MutableList<String> = mutableListOf()
            while (cursor.next().value) names += checkNotNull(cursor.getString(0))
            QueryResult.Value(names.toList())
        },
        parameters = 0,
    ).value
}
