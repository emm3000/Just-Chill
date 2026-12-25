package com.emm.justchill.core.database

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class InstalledDatabaseFileTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun `the app opens the file every installed version wrote, with the ledger already in it`() {
        writeLedgerOfAnInstalledVersion()

        val driver: SqlDriver = provideSqlDriver(context)

        val accountNames: List<String> = JustChillDatabase(driver).accountsQueries.all().executeAsList()
            .map(Accounts::name)
        driver.close()
        assertEquals(listOf("BCP"), accountNames)
    }

    private fun writeLedgerOfAnInstalledVersion() {
        val installed = AndroidSqliteDriver(JustChillDatabase.Schema, context, name = "com.emm.data.db")
        JustChillDatabase(installed).accountsQueries.insert(
            accountId = "account-1",
            name = "BCP",
            type = "Bank",
            currency = "PEN",
            updatedAt = 1_000L,
            createdAt = 1_000L,
        )
        installed.close()
    }
}
