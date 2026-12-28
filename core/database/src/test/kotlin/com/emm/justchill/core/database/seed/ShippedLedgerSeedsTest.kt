package com.emm.justchill.core.database.seed

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.emm.justchill.core.database.Categories
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.database.provideSqlDriver
import com.emm.justchill.core.domain.shared.backup.preview.CheckUntouchedLedgerUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock

@RunWith(RobolectricTestRunner::class)
class ShippedLedgerSeedsTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val newInstall: SqlDriver = provideSqlDriver(context)
    private val oldInstall: SqlDriver = AndroidSqliteDriver(JustChillDatabase.Schema, context, name = null)

    @After
    fun closeTheLedgers() {
        newInstall.close()
        oldInstall.close()
    }

    @Test
    fun `the ledger this build creates is untouched`() = runTest {
        assertTrue(isUntouched(newInstall))
    }

    @Test
    fun `a renamed category touches the ledger this build creates`() = runTest {
        val database = JustChillDatabase(newInstall)
        val seeded: Categories = database.categoriesQueries.all().executeAsList().first()

        database.categoriesQueries.insert(
            seeded.categoryId,
            "Menú",
            seeded.icon,
            seeded.color,
            seeded.categoryType,
            true,
            1L,
            1L,
        )

        assertFalse(isUntouched(newInstall))
    }

    @Test
    fun `a deleted category touches the ledger this build creates`() = runTest {
        val database = JustChillDatabase(newInstall)
        val seeded: Categories = database.categoriesQueries.all().executeAsList().first()

        database.categoriesQueries.softDelete(deletedAt = 1L, updatedAt = 1L, categoryId = seeded.categoryId)

        assertFalse(isUntouched(newInstall))
    }

    @Test
    fun `a movement already deleted leaves the ledger untouched`() = runTest {
        val database = JustChillDatabase(newInstall)
        database.accountsQueries.insert("deleted", "BCP", "Bank", "PEN", 1L, 1L)
        database.transactionsQueries.insertOrIgnoreFromBackup(
            "deleted", "Spend", 1_800L, "", "2026-12-20T12:00:00", null, "deleted", 1L, 1L,
        )
        database.transactionsQueries.softDeleteAllLive(deletedAt = 2L, updatedAt = 2L)
        database.accountsQueries.softDelete(deletedAt = 2L, updatedAt = 2L, accountId = "deleted")

        assertTrue(isUntouched(newInstall))
    }

    @Test
    fun `an install of release 2-7-0 is untouched`() = runTest {
        seedAsRelease270()

        assertTrue(isUntouched(oldInstall))
    }

    @Test
    fun `an install of release 1-6-0 is untouched`() = runTest {
        seedAsRelease270()
        oldInstall.execute(null, "DELETE FROM categories WHERE name IN ('Ventas', 'Propinas', 'Otros')", 0)

        assertTrue(isUntouched(oldInstall))
    }

    private fun seedAsRelease270() {
        val seed: String = checkNotNull(javaClass.getResource("/seed/release-2.7.0.sql")).readText()
        oldInstall.execute(null, seed, 0)
    }

    private suspend fun isUntouched(driver: SqlDriver): Boolean = CheckUntouchedLedgerUseCase(
        liveLedger = SqlDelightSnapshotStore(
            LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined),
            Clock.System,
        ),
        seeds = shippedLedgerSeeds(),
    )()
}
