package com.emm.justchill.core.backup

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.account.AccountLocalDataSource
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.database.split.DefaultSpendSplitRepository
import com.emm.justchill.core.database.split.SpendSplitLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionLocalDataSource
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.hasLocalChangesSince
import com.emm.justchill.core.domain.split.SpendSplit
import com.emm.justchill.core.domain.split.SplitPerson
import com.emm.justchill.core.domain.split.SplitSpendUseCase
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.inMemorySqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZoneContext
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class SplitLedgerBackupTest {

    private val driver: SqlDriver = inMemorySqliteDriver()
    private val database: JustChillDatabase = JustChillDatabase(driver)
    private val clock: MovableClock = MovableClock(Instant.parse("2026-12-20T18:50:00Z"))
    private val lastBackupAt: Long = Instant.parse("2026-12-21T00:00:00Z").toEpochMilliseconds()
    private val store: SqlDelightSnapshotStore = SqlDelightSnapshotStore(
        LedgerDatabase(database, Dispatchers.Unconfined),
        clock,
    )
    private val ids: UniqueIdProvider = object : UniqueIdProvider {
        private var issued: Int = 0
        override val id: String get() = "loan-${++issued}"
    }
    private val splitSpend: SplitSpendUseCase = SplitSpendUseCase(
        DefaultSpendSplitRepository(SpendSplitLocalDataSource(LedgerDatabase(database, Dispatchers.Unconfined), clock)),
        ids,
        clock,
        TimeZoneContext.System.get("America/Lima"),
    )
    private val lunch: Transaction = Transaction(
        transactionId = TransactionId("lunch"),
        type = TransactionType.Spend,
        amount = Money(8_000L),
        description = "Almuerzo",
        occurredAt = LocalDateTime(2026, Month.DECEMBER, 20, 13, 45),
        accountId = AccountId("yape"),
        categoryId = null,
    )

    @Before
    fun saveTheLunch() {
        JustChillDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        runBlocking {
            AccountLocalDataSource(LedgerDatabase(database, Dispatchers.Unconfined), clock).create(
                AccountUpsert(lunch.accountId, "Yape"),
            )
            TransactionLocalDataSource(LedgerDatabase(database, Dispatchers.Unconfined), clock).create(
                transactionId = lunch.transactionId.value,
                transactionInsert = TransactionInsert(
                    type = lunch.type,
                    amount = lunch.amount,
                    description = lunch.description,
                    categoryId = lunch.categoryId,
                    occurredAt = lunch.occurredAt,
                    accountId = lunch.accountId,
                ),
            )
        }
        clock.instant = Instant.parse("2026-12-27T15:00:00Z")
    }

    @After
    fun closeTheDatabase() {
        driver.close()
    }

    @Test
    fun `a split ledger comes back from its file as it was`() = runTest {
        splitTheLunch()
        val split: LocalSnapshot = store.export()
        val backup: DefaultBackupRepository = DefaultBackupRepository(store)
        val file: String = backup.exportToJson(exportedAt = lastBackupAt, appVersion = "3.0.0")
        driver.execute(null, "DELETE FROM loans", 0)
        driver.execute(null, "DELETE FROM transactions", 0)

        backup.importFromJson(file)

        val restored: LocalSnapshot = store.export()
        assertEquals(split, restored)
        assertEquals(listOf(Money(2_668L)), restored.transactions.map(Transaction::amount))
        assertEquals(listOf(Money(2_666L), Money(2_666L)), restored.loans.map(Loan::totalDue))
    }

    @Test
    fun `a split is a local change the next backup owes`() = runTest {
        assertFalse(hasLocalChangesSince(store.latestLocalChangeAt(), BackupMark.uploadedAt(lastBackupAt)))

        splitTheLunch()

        assertTrue(hasLocalChangesSince(store.latestLocalChangeAt(), BackupMark.uploadedAt(lastBackupAt)))
    }

    private suspend fun splitTheLunch() {
        splitSpend(SpendSplit(lunch, categoryName = null, people = listOf(SplitPerson("Ana"), SplitPerson("Beto"))))
    }

    private class MovableClock(var instant: Instant) : Clock {
        override fun now(): Instant = instant
    }
}
