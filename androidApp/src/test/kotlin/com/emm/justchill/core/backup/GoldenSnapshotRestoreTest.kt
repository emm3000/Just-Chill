package com.emm.justchill.core.backup

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.inMemorySqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

private const val TRUNK_SNAPSHOT: String = "/backup/snapshot-v4-trunk.json"
private const val LIMITS_SNAPSHOT: String = "/backup/snapshot-v5.json"
private const val CURRENT_SNAPSHOT: String = "/backup/snapshot-v6.json"

class GoldenSnapshotRestoreTest {

    private lateinit var driver: SqlDriver
    private lateinit var db: JustChillDatabase
    private lateinit var repository: DefaultBackupRepository

    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-08-14T00:00:00Z")
    }

    @Before
    fun setUp() {
        driver = inMemorySqliteDriver()
        JustChillDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        db = JustChillDatabase(driver)
        repository = DefaultBackupRepository(
            SqlDelightSnapshotStore(ledger = LedgerDatabase(db, Dispatchers.Unconfined), clock = clock),
        )
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `a snapshot written before the split restores every table`() = runTest {
        val stats: ImportStats = repository.importFromJson(snapshot(TRUNK_SNAPSHOT))

        assertEquals(
            ImportStats(
                accounts = 1,
                categories = 1,
                transactions = 1,
                recurring = 1,
                loans = 1,
                loanPayments = 1,
                monthlyLimits = 0,
            ),
            stats,
        )
    }

    @Test
    fun `a snapshot of the current version restores its limits`() = runTest {
        val stats: ImportStats = repository.importFromJson(snapshot(CURRENT_SNAPSHOT))

        assertEquals(2, stats.monthlyLimits)
    }

    @Test
    fun `restoring and exporting it again writes the same bytes`() = runTest {
        val original: String = snapshot(CURRENT_SNAPSHOT)

        repository.importFromJson(original)

        assertEquals(original, repository.exportToJson(exportedAt = EXPORTED_AT, appVersion = APP_VERSION))
    }

    @Test
    fun `a version 4 file exported again gains the version, the direction, an empty limits section`() = runTest {
        val original: String = snapshot(TRUNK_SNAPSHOT)
        val expected: String = original
            .replace(""""schemaVersion": 4""", """"schemaVersion": 6""")
            .replace(LENT_AT, LENT_AT_WITH_DIRECTION)
            .removeSuffix("\n}") + EMPTY_LIMITS_AND_END

        repository.importFromJson(original)

        assertEquals(expected, repository.exportToJson(exportedAt = EXPORTED_AT, appVersion = APP_VERSION))
    }

    @Test
    fun `a version 5 file exported again only gains the version with the direction`() = runTest {
        val original: String = snapshot(LIMITS_SNAPSHOT)
        val expected: String = original
            .replace(""""schemaVersion": 5""", """"schemaVersion": 6""")
            .replace(LENT_AT, LENT_AT_WITH_DIRECTION)

        repository.importFromJson(original)

        assertEquals(expected, repository.exportToJson(exportedAt = EXPORTED_AT, appVersion = APP_VERSION))
    }

    private fun snapshot(path: String): String = checkNotNull(javaClass.getResource(path)).readText()

    private companion object {
        const val EXPORTED_AT: Long = 1_755_000_000_000L
        const val APP_VERSION: String = "1.2.3"
        const val LENT_AT: String = """"lentAt": "2026-05-23T09:33:20""""
        const val LENT_AT_WITH_DIRECTION: String = """$LENT_AT,
            "direction": "Lent""""
        const val EMPTY_LIMITS_AND_END: String = """,
    "monthlyLimits": []
}"""
    }
}
