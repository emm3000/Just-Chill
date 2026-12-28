package com.emm.justchill.core.database

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.Test
import kotlin.test.assertEquals

private const val RESTAURANTS_ID: String = "9d2a0c6e-9d3b-4a2e-9d71-1a3e8d5a6b02"
private const val TAXI_ID: String = "b2c3d4e5-6a7b-4c9d-a1b2-c3d4e5f607"

@RunWith(RobolectricTestRunner::class)
class SeedLeavesAnInstalledLedgerAloneTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    private lateinit var categoriesWritten: List<Categories>
    private lateinit var driver: SqlDriver
    private lateinit var database: JustChillDatabase

    @Before
    fun openTheInstalledLedger() {
        categoriesWritten = writeLedgerOfTheOldSeed()
        driver = provideSqlDriver(context)
        database = JustChillDatabase(driver)
    }

    @After
    fun closeTheLedger() {
        driver.close()
    }

    @Test
    fun `an installed ledger keeps every category as it was`() {
        assertEquals(categoriesWritten, database.categoriesQueries.all().executeAsList())
    }

    @Test
    fun `an installed ledger gains no account`() {
        assertEquals(emptyList(), database.accountsQueries.all().executeAsList())
    }

    private fun writeLedgerOfTheOldSeed(): List<Categories> {
        val installed = AndroidSqliteDriver(JustChillDatabase.Schema, context, name = DATABASE_NAME)
        val ledger = JustChillDatabase(installed)
        ledger.insertCategory(RESTAURANTS_ID, name = "Restaurantes", icon = "food")
        ledger.insertCategory(TAXI_ID, name = "Taxi", icon = "taxi")
        val written: List<Categories> = ledger.categoriesQueries.all().executeAsList()
        installed.close()
        return written
    }

    private fun JustChillDatabase.insertCategory(id: String, name: String, icon: String) {
        categoriesQueries.insert(id, name, icon, "orange", "Spend", true, 1_736_800_000_000L, 1_736_800_000_000L)
    }
}
