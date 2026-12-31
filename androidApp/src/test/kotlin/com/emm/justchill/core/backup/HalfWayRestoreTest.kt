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
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.CopyOrigin
import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.RestoreSnapshotUseCase
import com.emm.justchill.core.domain.shared.backup.preview.PreviewRestoreUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.registerSqliteDriverOfThisClassLoader
import com.emm.justchill.core.testing.EMPTY_LEDGER
import com.emm.justchill.core.testing.FakeDriveCopyMemory
import kotlinx.coroutines.Dispatchers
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
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class HalfWayRestoreTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val clock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }
    private lateinit var databaseFile: File
    private lateinit var driver: DriverWatchingWrites
    private lateinit var store: SqlDelightSnapshotStore
    private lateinit var restoreSnapshot: RestoreSnapshotUseCase
    private lateinit var previewRestore: PreviewRestoreUseCase

    @Before
    fun openThePhone() {
        databaseFile = folder.newFile("phone.db")
        driver = DriverWatchingWrites(openLedger(databaseFile))
        JustChillDatabase.Schema.create(driver)
        store = SqlDelightSnapshotStore(LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined), clock)
        previewRestore = PreviewRestoreUseCase(store, shippedLedgerSeeds(), TimeZone.UTC, Dispatchers.Unconfined)
        restoreSnapshot = RestoreSnapshotUseCase(previewRestore, store, FakeDriveCopyMemory())
    }

    @After
    fun closeThePhone() {
        driver.close()
    }

    @Test
    fun `a replacement that fails half way leaves every row as it was`() = runTest {
        store.replaceAllWith(PHONE_WITH_EVERYTHING)
        val before: Map<String, List<List<String?>>> = driver.everyLedgerRow()
        driver.onInsertOfTheLimit = { throw SQLiteFullException("disk full") }

        assertFailsWith<DomainException.DatabaseError> { bringBackTheFile() }

        assertEquals(before, driver.everyLedgerRow())
    }

    @Test
    fun `a process that ends half way opens with the ledger as it was`() = runTest {
        store.replaceAllWith(PHONE_WITH_EVERYTHING)
        val before: Map<String, List<List<String?>>> = driver.everyLedgerRow()
        val whatTheDiskHeld: File = folder.newFile("after-the-crash.db")
        driver.onInsertOfTheLimit = { whatTheDiskHeld.takeImageOf(databaseFile) }

        bringBackTheFile()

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

    private suspend fun bringBackTheFile() {
        val copy: DatedSnapshot = DefaultSnapshotReader().read(frozenFileOf(version = 6))
        restoreSnapshot(copy, previewRestore(copy), CopyOrigin.File)
    }

    private companion object {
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
        val PHONE_WITH_EVERYTHING: LocalSnapshot = EMPTY_LEDGER.copy(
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
            loans = listOf(BORROWED),
            monthlyLimits = listOf(LIMIT),
        )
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
