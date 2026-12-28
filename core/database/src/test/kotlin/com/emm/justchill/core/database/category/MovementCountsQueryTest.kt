package com.emm.justchill.core.database.category

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.category.MovementCounts
import com.emm.justchill.core.domain.category.MovementCountsRepository
import com.emm.justchill.core.domain.shared.CategoryId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

private const val FOOD: String = "food"
private const val PETS: String = "pets"
private const val SALARY: String = "salary"

class MovementCountsQueryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var counts: MovementCountsRepository

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        JustChillDatabase.Schema.create(driver)
        execute("PRAGMA foreign_keys=ON")
        execute("INSERT INTO accounts(accountId, name, updatedAt, createdAt) VALUES ('yape', 'Yape', 1, 1)")
        insertCategory(FOOD, type = "Spend")
        insertCategory(PETS, type = "Spend")
        insertCategory(SALARY, type = "Income")
        counts = DefaultMovementCountsRepository(
            MovementCountsLocalDataSource(LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined)),
        )
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `each category counts its own movements`() = runTest {
        insertMovement("lunch", FOOD)
        insertMovement("dinner", FOOD)
        insertMovement("vet", PETS)
        insertMovement("payday", SALARY, type = "Income")

        val byCategory: Map<CategoryId, Int> = read().byCategory

        assertEquals(mapOf(CategoryId(FOOD) to 2, CategoryId(PETS) to 1, CategoryId(SALARY) to 1), byCategory)
    }

    @Test
    fun `a category with no movement is not in the counts`() = runTest {
        insertMovement("lunch", FOOD)

        assertEquals(MovementCounts(mapOf(CategoryId(FOOD) to 1), uncategorizedSpends = 0), read())
    }

    @Test
    fun `a deleted movement is not counted in its category`() = runTest {
        insertMovement("lunch", FOOD)
        insertMovement("dinner", FOOD, isDeleted = true)

        assertEquals(mapOf(CategoryId(FOOD) to 1), read().byCategory)
    }

    @Test
    fun `spends with no category are counted apart`() = runTest {
        insertMovement("lunch", FOOD)
        insertMovement("taxi", categoryId = null)
        insertMovement("tip", categoryId = null)

        assertEquals(MovementCounts(mapOf(CategoryId(FOOD) to 1), uncategorizedSpends = 2), read())
    }

    @Test
    fun `an income with no category is not an uncategorized spend`() = runTest {
        insertMovement("taxi", categoryId = null)
        insertMovement("gift", categoryId = null, type = "Income")

        assertEquals(1, read().uncategorizedSpends)
    }

    @Test
    fun `a deleted spend with no category is not counted`() = runTest {
        insertMovement("taxi", categoryId = null)
        insertMovement("tip", categoryId = null, isDeleted = true)

        assertEquals(1, read().uncategorizedSpends)
    }

    @Test
    fun `the spends of a deleted category count as uncategorized`() = runTest {
        insertMovement("vet", PETS)
        insertMovement("taxi", categoryId = null)

        deleteCategory(PETS)

        assertEquals(MovementCounts(emptyMap(), uncategorizedSpends = 2), read())
    }

    @Test
    fun `the incomes of a deleted category are not counted`() = runTest {
        insertMovement("payday", SALARY, type = "Income")
        insertMovement("taxi", categoryId = null)

        deleteCategory(SALARY)

        assertEquals(MovementCounts(emptyMap(), uncategorizedSpends = 1), read())
    }

    @Test
    fun `a ledger with no movements has no counts`() = runTest {
        assertEquals(MovementCounts(emptyMap(), uncategorizedSpends = 0), read())
    }

    private suspend fun read(): MovementCounts = counts.movementCounts().first()

    private fun insertCategory(id: String, type: String) {
        execute(
            "INSERT INTO categories(categoryId, name, icon, color, categoryType, updatedAt, createdAt) " +
                "VALUES ('$id', '$id', 'food', 'orange', '$type', 1, 1)",
        )
    }

    private fun deleteCategory(id: String) {
        execute("UPDATE categories SET deletedAt = 2 WHERE categoryId = '$id'")
    }

    private fun insertMovement(id: String, categoryId: String?, type: String = "Spend", isDeleted: Boolean = false) {
        val category: String = categoryId?.let { value: String -> "'$value'" } ?: "NULL"
        val deletedAt: String = if (isDeleted) "2" else "NULL"
        execute(
            "INSERT INTO transactions(transactionId, type, amount, occurredAt, categoryId, accountId, createdAt, " +
                "updatedAt, deletedAt) VALUES ('$id', '$type', 100, '2026-12-10T12:00:00', $category, 'yape', 1, 1, " +
                "$deletedAt)",
        )
    }

    private fun execute(sql: String) {
        driver.execute(identifier = null, sql = sql, parameters = 0)
    }
}
