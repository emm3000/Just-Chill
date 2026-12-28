package com.emm.justchill.core.backup

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.Loans
import com.emm.justchill.core.database.Monthly_limits
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.inMemorySqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class BackupV5CompatibilityTest {

    private val phoneClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }

    private val file: String = checkNotNull(javaClass.getResource("/backup/snapshot-v5.json")).readText()

    private lateinit var driver: SqlDriver
    private lateinit var database: JustChillDatabase
    private lateinit var backups: DefaultBackupRepository

    @Before
    fun setUp() {
        driver = inMemorySqliteDriver()
        JustChillDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        database = JustChillDatabase(driver)
        backups = DefaultBackupRepository(
            SqlDelightSnapshotStore(LedgerDatabase(database, Dispatchers.Unconfined), phoneClock),
        )
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `the frozen version 5 shape parses every section of a version 5 file`() {
        val payload: ExportPayloadV5Dto = Json.decodeFromString(file)

        assertEquals(
            listOf("acc-1", "cat-1", "tx-1", "rec-1", "loan-1", "pay-1", "2026-05", "2026-07"),
            payload.accounts.map { it.accountId } +
                payload.categories.map { it.categoryId } +
                payload.transactions.map { it.transactionId } +
                payload.recurringMovements.map { it.recurringMovementId } +
                payload.loans.map { it.loanId } +
                payload.loanPayments.map { it.paymentId } +
                payload.monthlyLimits.map { it.month },
        )
    }

    @Test
    fun `a version 5 file reaches the import declaring version 5`() {
        assertEquals(BACKUP_SCHEMA_VERSION_V5, decodeBackupPayload(file).declaredVersion)
    }

    @Test
    fun `a version 5 file restores every section it carries`() = runTest {
        val stats: ImportStats = backups.importFromJson(file)

        assertEquals(
            ImportStats(
                accounts = 1,
                categories = 1,
                transactions = 1,
                recurring = 1,
                loans = 1,
                loanPayments = 1,
                monthlyLimits = 2,
            ),
            stats,
        )
    }

    @Test
    fun `every limit of a version 5 file lands in its month`() = runTest {
        backups.importFromJson(file)

        val rows: List<Monthly_limits> = database.monthly_limitsQueries.all().executeAsList()
        assertEquals(mapOf("2026-05" to 150_000L, "2026-07" to null), rows.associate { it.month to it.amount })
    }

    @Test
    fun `every field of a version 5 loan lands in its row`() = runTest {
        backups.importFromJson(file)

        val restoredAt: Long = phoneClock.now().toEpochMilliseconds()
        assertEquals(
            Loans(
                loanId = "loan-1",
                personName = "Rosa",
                personKey = "rosa",
                principal = 30_000L,
                interestBps = 0L,
                totalDue = 30_000L,
                note = "Prestamo",
                lentAt = "2026-05-23T09:33:20",
                createdAt = restoredAt,
                updatedAt = restoredAt,
                userId = null,
                deletedAt = null,
                syncState = "Pending",
                direction = "Lent",
            ),
            database.loansQueries.byId("loan-1").executeAsOne(),
        )
    }
}
