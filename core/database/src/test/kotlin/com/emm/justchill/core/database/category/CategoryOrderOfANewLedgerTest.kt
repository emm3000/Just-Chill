package com.emm.justchill.core.database.category

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.provideSqlDriver
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.Test
import kotlin.test.assertEquals

private const val DECEMBER_11_MILLIS: Long = 1_797_000_000_000L
private const val GIFTS_ID: String = "af82f121-30f3-4331-bb7f-c726f2a4af3c"
private const val CASH_ID: String = "ec1cf1d3-48e3-4237-9aa0-1dd9be3e6da3"

@RunWith(RobolectricTestRunner::class)
class CategoryOrderOfANewLedgerTest {

    private val driver: SqlDriver = provideSqlDriver(RuntimeEnvironment.getApplication())
    private val database: JustChillDatabase = JustChillDatabase(driver)
    private val getCategoryOrder: GetCategoryOrderUseCase =
        GetCategoryOrderUseCase(
            DefaultCategoryUsageRepository(
                CategoryUsageLocalDataSource(LedgerDatabase(database, Dispatchers.Unconfined)),
            ),
            TimeZone.UTC,
        )

    private val seedOrder: List<String> = listOf(
        "Comida",
        "Transporte",
        "Mercado",
        "Salidas",
        "Casa",
        "Salud",
        "Servicios",
        "Ropa",
        "Estudios",
        "Regalos",
        "Otros",
    )

    @After
    fun closeTheLedger() {
        driver.close()
    }

    @Test
    fun `a new ledger starts in the order of the seed`() = runTest {
        assertEquals(seedOrder, spendNamesOfDecember())
    }

    @Test
    fun `a movement of this month moves no category`() = runTest {
        saveInGifts(occurredAt = "2026-12-10T12:00:00")

        assertEquals(seedOrder, spendNamesOfDecember())
    }

    @Test
    fun `a movement of last month saved in this one moves no category`() = runTest {
        saveInGifts(occurredAt = "2026-11-30T12:00:00")

        assertEquals(seedOrder, spendNamesOfDecember())
    }

    private suspend fun spendNamesOfDecember(): List<String> =
        getCategoryOrder(CategoryType.Spend, YearMonth(2026, Month.DECEMBER)).first().categories.map(Category::name)

    private fun saveInGifts(occurredAt: String) {
        database.transactionsQueries.insert(
            transactionId = "gift",
            type = "Spend",
            amount = 1_800L,
            description = "",
            occurredAt = occurredAt,
            categoryId = GIFTS_ID,
            accountId = CASH_ID,
            createdAt = DECEMBER_11_MILLIS,
            updatedAt = DECEMBER_11_MILLIS,
        )
    }
}
