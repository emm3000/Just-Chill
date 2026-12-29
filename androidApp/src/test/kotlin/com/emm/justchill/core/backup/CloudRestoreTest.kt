package com.emm.justchill.core.backup

import android.database.sqlite.SQLiteFullException
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.database.seed.shippedLedgerSeeds
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.RestoreOutcome
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.domain.shared.backup.cloud.RestoreCloudSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.cloud.VerifiedCloudSnapshot
import com.emm.justchill.core.domain.shared.backup.hasLocalChangesSince
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.registerSqliteDriverOfThisClassLoader
import com.emm.justchill.core.testing.EMPTY_LEDGER
import com.emm.justchill.shell.SignedInAuthRepository
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Properties
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class CloudRestoreTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private var now: Instant = Instant.parse("2026-12-28T15:00:00Z")
    private val movingClock: Clock = object : Clock {
        override fun now(): Instant = now
    }
    private val metadata = DefaultBackupMetadataStore(MapSettings())
    private lateinit var databaseFile: File
    private lateinit var driver: DriverWatchingWrites
    private lateinit var store: SqlDelightSnapshotStore
    private lateinit var restoreCloudSnapshot: RestoreCloudSnapshotUseCase
    private lateinit var previewRestore: PreviewRestoreUseCase

    @Before
    fun openThePhone() {
        databaseFile = folder.newFile("phone.db")
        driver = DriverWatchingWrites(openLedger(databaseFile))
        JustChillDatabase.Schema.create(driver)
        store = SqlDelightSnapshotStore(LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined), movingClock)
        previewRestore = PreviewRestoreUseCase(store, shippedLedgerSeeds(), TimeZone.UTC, Dispatchers.Unconfined)
        restoreCloudSnapshot = RestoreCloudSnapshotUseCase(
            remoteWriteMutex = RemoteWriteMutex(),
            authRepository = SignedInAuthRepository(),
            previewRestore = previewRestore,
            snapshotStore = store,
            backupMarkRecorder = metadata::setMark,
        )
    }

    @After
    fun closeThePhone() {
        driver.close()
    }

    @Test
    fun `what landed is told in figures`() = runTest {
        fillThePhone(PHONE)

        val outcome: RestoreOutcome = bringBack("snapshot-v6.json")

        val landed = ImportStats(
            accounts = 1,
            categories = 1,
            transactions = 1,
            recurring = 1,
            loans = 2,
            loanPayments = 2,
            monthlyLimits = 2,
        )
        assertEquals(RestoreOutcome.Restored(landed), outcome)
        assertEquals(listOf(TransactionId("tx-1")), store.export().transactions.map { it.transactionId })
    }

    @Test
    fun `a snapshot that replaced everything leaves no local change`() = runTest {
        fillThePhone(PHONE_WITH_EVERYTHING)

        bringBack("snapshot-v6.json")

        assertFalse(hasLocalChange())
    }

    @Test
    fun `the page gives the day of the snapshot that came back`() = runTest {
        fillThePhone(PHONE)

        bringBack("snapshot-v6.json")

        assertEquals(TAKEN_AT.toEpochMilliseconds(), metadata.mark(USER_ID)?.snapshotTakenAt)
    }

    @Test
    fun `a movement saved after the restore is a local change`() = runTest {
        fillThePhone(PHONE)
        bringBack("snapshot-v6.json")
        now = Instant.parse("2026-12-28T15:00:00.001Z")

        JustChillDatabase(driver).transactionsQueries.softDeleteAllLive(
            deletedAt = now.toEpochMilliseconds(),
            updatedAt = now.toEpochMilliseconds(),
        )

        assertTrue(hasLocalChange())
    }

    @Test
    fun `a snapshot older than the borrowed debts leaves a local change when the phone had one`() = runTest {
        fillThePhone(PHONE.copy(loans = listOf(BORROWED)))

        bringBack("snapshot-v5.json")

        assertTrue(hasLocalChange())
    }

    @Test
    fun `a snapshot older than the limit leaves a local change when the phone had one`() = runTest {
        fillThePhone(PHONE.copy(monthlyLimits = listOf(LIMIT)))

        bringBack("snapshot-v4-trunk.json")

        assertTrue(hasLocalChange())
    }

    @Test
    fun `an older snapshot leaves no local change when the phone had nothing it leaves alone`() = runTest {
        fillThePhone(PHONE)

        bringBack("snapshot-v4-trunk.json")

        assertFalse(hasLocalChange())
    }

    @Test
    fun `a file is a local change though the phone was backed up`() = runTest {
        fillThePhone(PHONE)
        bringBack("snapshot-v6.json")
        now = Instant.parse("2026-12-28T16:00:00Z")

        val copy: DatedSnapshot = DefaultSnapshotReader().read(goldenFile("snapshot-v6.json"))
        val outcome: RestoreOutcome =
            RestoreSnapshotUseCase(RemoteWriteMutex(), previewRestore, store) { }(copy, shown = previewRestore(copy))
        assertIs<RestoreOutcome.Restored>(outcome)

        assertTrue(hasLocalChange())
    }

    @Test
    fun `a replacement that fails half way leaves every row as it was`() = runTest {
        fillThePhone(PHONE_WITH_EVERYTHING)
        val before: Map<String, List<List<String?>>> = driver.everyLedgerRow()
        driver.onInsertOfTheLimit = { throw SQLiteFullException("disk full") }

        assertFailsWith<DomainException.DatabaseError> { bringBack("snapshot-v6.json") }

        assertEquals(before, driver.everyLedgerRow())
        assertNull(metadata.mark(USER_ID))
    }

    @Test
    fun `a process that ends half way opens with the ledger as it was`() = runTest {
        fillThePhone(PHONE_WITH_EVERYTHING)
        val before: Map<String, List<List<String?>>> = driver.everyLedgerRow()
        val whatTheDiskHeld: File = folder.newFile("after-the-crash.db")
        driver.onInsertOfTheLimit = { whatTheDiskHeld.takeImageOf(databaseFile) }

        bringBack("snapshot-v6.json")

        val reopened: SqlDriver = openLedger(whatTheDiskHeld)
        assertEquals(before, reopened.everyLedgerRow())
        reopened.close()
    }

    private fun File.takeImageOf(database: File) {
        val journal = File("${database.path}-journal")
        assertTrue(journal.length() > 0, "the transaction had to be open on disk")
        database.copyTo(this, overwrite = true)
        journal.copyTo(File("$path-journal"), overwrite = true)
    }

    private fun openLedger(file: File): SqlDriver {
        registerSqliteDriverOfThisClassLoader()
        val settings = Properties()
        settings["foreign_keys"] = "true"
        settings["cache_size"] = "1"
        return JdbcSqliteDriver("jdbc:sqlite:${file.path}", settings)
    }

    private fun fillThePhone(ledger: LocalSnapshot): Unit = runBlocking {
        val restoring: Instant = now
        now = Instant.parse("2026-12-24T15:00:00Z")
        store.replaceAllWith(ledger)
        now = restoring
    }

    private suspend fun bringBack(file: String): RestoreOutcome {
        val source = CloudSnapshot(
            userId = USER_ID,
            fileName = file,
            takenAt = TAKEN_AT,
            takenAtLocalTime = LocalDateTime(2026, Month.DECEMBER, 20, 15, 0),
        )
        val verified = VerifiedCloudSnapshot(source, DefaultSnapshotReader().read(goldenFile(file)))
        return restoreCloudSnapshot(verified, confirmed = previewRestore(verified.datedSnapshot))
    }

    private suspend fun hasLocalChange(): Boolean {
        val mark: BackupMark = checkNotNull(metadata.mark(USER_ID))
        return hasLocalChangesSince(store.latestLocalChangeAt(), mark)
    }

    private fun goldenFile(name: String): String = checkNotNull(javaClass.getResource("/backup/$name")).readText()

    private companion object {
        const val USER_ID: String = "ana"
        val TAKEN_AT: Instant = Instant.parse("2026-12-20T15:00:00Z")
        val NOON: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 20, 12, 0)
        val WALLET: Account = Account(AccountId("wallet"), "Billetera")
        val LIMIT: MonthlyLimit = MonthlyLimit(YearMonth(2026, Month.OCTOBER), Money(100_000L))
        val BORROWED: Loan = Loan(
            id = LoanId("borrowed-on-phone"),
            personName = "Ana",
            personKey = "ana",
            principal = Money(10_000L),
            interestBps = 0,
            totalDue = Money(10_000L),
            note = "",
            lentAt = NOON,
            direction = LoanDirection.Borrowed,
        )
        val PHONE: LocalSnapshot = EMPTY_LEDGER.copy(
            accounts = listOf(WALLET),
            transactions = listOf(
                Transaction(
                    transactionId = TransactionId("only-on-phone"),
                    type = TransactionType.Spend,
                    amount = Money(1_800L),
                    description = "",
                    occurredAt = NOON,
                    accountId = WALLET.accountId,
                    categoryId = null,
                ),
            ),
        )
        val PHONE_WITH_EVERYTHING: LocalSnapshot = PHONE.copy(loans = listOf(BORROWED), monthlyLimits = listOf(LIMIT))
    }
}

private class DriverWatchingWrites(private val driver: SqlDriver) : SqlDriver by driver {

    var onInsertOfTheLimit: () -> Unit = {}

    override fun execute(
        identifier: Int?,
        sql: String,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<Long> {
        if (sql.startsWith("INSERT") && "monthly_limits" in sql) onInsertOfTheLimit()
        return driver.execute(identifier, sql, parameters, binders)
    }
}
