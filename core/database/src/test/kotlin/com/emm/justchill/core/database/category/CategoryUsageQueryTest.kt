package com.emm.justchill.core.database.category

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUsage
import com.emm.justchill.core.domain.shared.MonthRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

private const val MONTH_STARTED_AT: Long = 1_000_000L
private const val BEFORE_THE_MONTH: Long = MONTH_STARTED_AT - 1

class CategoryUsageQueryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var repository: DefaultCategoryUsageRepository

    @Before
    fun openTheLedger() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        JustChillDatabase.Schema.create(driver)
        repository = DefaultCategoryUsageRepository(
            CategoryUsageLocalDataSource(LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined)),
        )
        exec("PRAGMA foreign_keys=ON")
        exec("INSERT INTO accounts(accountId, name, updatedAt, createdAt) VALUES ('cash', 'Efectivo', 1, 1)")
        insertCategory("food")
    }

    @After
    fun closeTheLedger() {
        driver.close()
    }

    @Test
    fun `every movement of the months counts once`() = runTest {
        insertMovement("first", occurredAt = "2026-09-10T12:00:00", createdAt = 1L)
        insertMovement("second", occurredAt = "2026-11-20T08:30:00", createdAt = 2L)

        assertEquals(2, foodUsage().timesUsed)
    }

    @Test
    fun `the last use is the latest movement of the months`() = runTest {
        insertMovement("late", occurredAt = "2026-11-20T08:30:00", createdAt = 1L)
        insertMovement("early", occurredAt = "2026-09-10T12:00:00", createdAt = 2L)
        insertMovement("this-month", occurredAt = "2026-12-02T12:00:00", createdAt = 3L)

        assertEquals(LocalDateTime(2026, Month.NOVEMBER, 20, 8, 30), foodUsage().lastUsedAt)
    }

    @Test
    fun `the first second of the months counts`() = runTest {
        insertMovement("first-second", occurredAt = "2026-09-01T00:00:00")

        assertEquals(1, foodUsage().timesUsed)
    }

    @Test
    fun `the second before the months does not count`() = runTest {
        insertMovement("too-old", occurredAt = "2026-08-31T23:59:59")

        assertEquals(0, foodUsage().timesUsed)
    }

    @Test
    fun `the last second of the months counts`() = runTest {
        insertMovement("last-second", occurredAt = "2026-11-30T23:59:59")

        assertEquals(1, foodUsage().timesUsed)
    }

    @Test
    fun `a movement of this month does not count`() = runTest {
        insertMovement("this-month", occurredAt = "2026-12-01T00:00:00")

        assertEquals(0, foodUsage().timesUsed)
    }

    @Test
    fun `a movement dated ahead does not count`() = runTest {
        insertMovement("ahead", occurredAt = "2027-02-01T12:00:00")

        assertEquals(0, foodUsage().timesUsed)
    }

    @Test
    fun `a movement dated ahead is still the last one saved`() = runTest {
        insertMovement("ahead", occurredAt = "2027-02-01T12:00:00", createdAt = 7L)

        assertEquals(Instant.fromEpochMilliseconds(7L), foodUsage().lastSavedAt)
    }

    @Test
    fun `a movement of last month saved before this one began counts`() = runTest {
        insertMovement("in-time", occurredAt = "2026-11-30T12:00:00", createdAt = BEFORE_THE_MONTH)

        assertEquals(1, foodUsage().timesUsed)
    }

    @Test
    fun `a movement of last month saved once this one began does not count`() = runTest {
        insertMovement("belated", occurredAt = "2026-11-30T12:00:00", createdAt = MONTH_STARTED_AT)

        assertEquals(0, foodUsage().timesUsed)
    }

    @Test
    fun `the movements a restore wrote together this month count`() = runTest {
        insertMovement("restored-1", occurredAt = "2026-10-05T12:00:00", createdAt = MONTH_STARTED_AT + 5)
        insertMovement("restored-2", occurredAt = "2026-11-05T12:00:00", createdAt = MONTH_STARTED_AT + 5)

        assertEquals(2, foodUsage().timesUsed)
    }

    @Test
    fun `a deleted movement does not count`() = runTest {
        insertMovement("deleted", occurredAt = "2026-10-05T12:00:00", deletedAt = 9L)

        assertEquals(0, foodUsage().timesUsed)
    }

    @Test
    fun `a deleted movement is not the last one saved`() = runTest {
        insertMovement("deleted", occurredAt = "2026-10-05T12:00:00", deletedAt = 9L)

        assertNull(foodUsage().lastSavedAt)
    }

    @Test
    fun `the last save is the newest row whatever its date`() = runTest {
        insertMovement("saved-last", occurredAt = "2026-10-05T12:00:00", createdAt = 20L)
        insertMovement("dated-last", occurredAt = "2026-12-05T12:00:00", createdAt = 10L)

        assertEquals(Instant.fromEpochMilliseconds(20L), foodUsage().lastSavedAt)
    }

    @Test
    fun `the latest movement is the one dated last`() = runTest {
        insertMovement("saved-last", occurredAt = "2026-10-05T12:00:00", createdAt = 20L)
        insertMovement("dated-last", occurredAt = "2026-12-05T12:00:00", createdAt = 10L)

        assertEquals(LocalDateTime(2026, Month.DECEMBER, 5, 12, 0), foodUsage().latestMovementAt)
    }

    @Test
    fun `a category never used is there with no use`() = runTest {
        val usage: CategoryUsage = foodUsage()

        assertEquals(
            listOf(0, null, null, null),
            usage.run { listOf(timesUsed, lastUsedAt, lastSavedAt, latestMovementAt) },
        )
    }

    @Test
    fun `a movement without a category gives no use to any`() = runTest {
        insertMovement("uncategorized", occurredAt = "2026-10-05T12:00:00", categoryId = null)

        assertEquals(listOf(0), usagesOf(CategoryType.Spend).map(CategoryUsage::timesUsed))
    }

    @Test
    fun `a deleted category is not there`() = runTest {
        insertCategory("deleted", deletedAt = 9L)

        assertEquals(listOf("food"), usagesOf(CategoryType.Spend).map { it.category.name })
    }

    @Test
    fun `a category of the other type is not there`() = runTest {
        insertCategory("salary", type = "Income")

        assertEquals(listOf("food"), usagesOf(CategoryType.Spend).map { it.category.name })
    }

    @Test
    fun `a category says when it was created`() = runTest {
        insertCategory("salary", type = "Income", createdAt = 42L)

        assertEquals(Instant.fromEpochMilliseconds(42L), usagesOf(CategoryType.Income).single().createdAt)
    }

    private suspend fun foodUsage(): CategoryUsage = usagesOf(CategoryType.Spend).single()

    private suspend fun usagesOf(type: CategoryType): List<CategoryUsage> = repository.usagesOf(
        type = type,
        months = MonthRange("2026-09-01", "2026-12-01"),
        savedBefore = Instant.fromEpochMilliseconds(MONTH_STARTED_AT),
    ).first()

    private fun exec(sql: String) {
        driver.execute(identifier = null, sql = sql, parameters = 0)
    }

    private fun insertCategory(id: String, type: String = "Spend", createdAt: Long = 1L, deletedAt: Long? = null) {
        exec(
            "INSERT INTO categories(categoryId, name, icon, color, categoryType, updatedAt, createdAt, deletedAt) " +
                "VALUES ('$id', '$id', 'food', 'orange', '$type', 1, $createdAt, $deletedAt)",
        )
    }

    private fun insertMovement(
        id: String,
        occurredAt: String,
        createdAt: Long = 1L,
        deletedAt: Long? = null,
        categoryId: String? = "food",
    ) {
        val categoryValue: String = categoryId?.let { "'$it'" } ?: "NULL"
        exec(
            "INSERT INTO transactions(transactionId, type, amount, occurredAt, categoryId, accountId, createdAt, " +
                "updatedAt, deletedAt) VALUES ('$id', 'Spend', 100, '$occurredAt', $categoryValue, 'cash', " +
                "$createdAt, 1, $deletedAt)",
        )
    }
}
