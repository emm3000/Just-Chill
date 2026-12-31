package com.emm.justchill.core.database.backup

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.SEED_DEFAULT_ACCOUNT
import com.emm.justchill.core.database.SEED_DEFAULT_CATEGORIES
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

class OldestChangeNotCopiedTest {

    private lateinit var driver: SqlDriver
    private lateinit var db: JustChillDatabase
    private lateinit var store: SnapshotStore

    private val today: Instant = Instant.parse("2026-12-30T15:00:00Z")
    private val clock: Clock = object : Clock {
        override fun now(): Instant = today
    }

    @Before
    fun installTheApp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        JustChillDatabase.Schema.create(driver)
        driver.execute(null, SEED_DEFAULT_ACCOUNT, 0)
        driver.execute(null, SEED_DEFAULT_CATEGORIES, 0)
        db = JustChillDatabase(driver)
        store = SqlDelightSnapshotStore(ledger = LedgerDatabase(db, Dispatchers.Unconfined), clock = clock)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `the seed is not a change that waits for the first copy`() = runTest {
        assertNull(store.oldestChangeNotCopied(lastReading = null))
    }

    @Test
    fun `before the first copy it is the oldest row made by hand`() = runTest {
        createAccount("yape", at = today - 3.days)
        createAccount("plin", at = today)

        assertEquals(today - 3.days, store.oldestChangeNotCopied(lastReading = null))
    }

    @Test
    fun `before the first copy what is already deleted does not wait`() = runTest {
        createAccount("yape", at = today - 10.days)
        deleteAccount("yape", at = today - 9.days)
        createAccount("plin", at = today)

        assertEquals(today, store.oldestChangeNotCopied(lastReading = null))
    }

    @Test
    fun `after a copy it is the oldest change that the copy does not hold`() = runTest {
        createAccount("copied", at = today - 10.days)
        createAccount("yape", at = today - 2.days)
        createAccount("plin", at = today)

        assertEquals(today - 2.days, store.oldestChangeNotCopied(lastReading = today - 5.days))
    }

    @Test
    fun `a change in the millisecond of the reading is not in the copy`() = runTest {
        createAccount("yape", at = today)

        assertEquals(today, store.oldestChangeNotCopied(lastReading = today))
        assertNull(store.oldestChangeNotCopied(lastReading = today + 1.milliseconds))
    }

    @Test
    fun `after a copy a deletion waits as any change`() = runTest {
        createAccount("yape", at = today - 10.days)
        deleteAccount("yape", at = today - 2.days)

        assertEquals(today - 2.days, store.oldestChangeNotCopied(lastReading = today - 5.days))
    }

    @Test
    fun `a change waits whatever its table is`() = runTest {
        val stamp: Long = today.toEpochMilliseconds()
        val rows: Map<String, () -> Unit> = mapOf(
            "accounts" to { createAccount("yape", at = today) },
            "categories" to { insertCategory(stamp) },
            "transactions" to { insertTransaction(stamp) },
            "recurring_movements" to { insertTemplate(stamp) },
            "loans" to { insertLoan(stamp) },
            "loan_payments" to { insertLoanPayment(stamp) },
            "monthly_limits" to { insertMonthlyLimit(stamp) },
        )

        rows.forEach { [table: String, insert: () -> Unit] ->
            insert()
            assertEquals(today, store.oldestChangeNotCopied(lastReading = null), table)
            driver.execute(null, "DELETE FROM $table", 0)
        }
    }

    private fun createAccount(id: String, at: Instant) {
        val stamp: Long = at.toEpochMilliseconds()
        db.accountsQueries.insert(id, name = id, type = "Cash", currency = "PEN", updatedAt = stamp, createdAt = stamp)
    }

    private fun deleteAccount(id: String, at: Instant) {
        val stamp: Long = at.toEpochMilliseconds()
        db.accountsQueries.softDelete(deletedAt = stamp, updatedAt = stamp, accountId = id)
    }

    private fun insertCategory(stamp: Long) {
        db.categoriesQueries.insert(
            categoryId = "cat-1",
            name = "Mascota",
            icon = "work",
            color = "green",
            categoryType = "Spend",
            isDefault = false,
            updatedAt = stamp,
            createdAt = stamp,
        )
    }

    private fun insertTransaction(stamp: Long) {
        db.transactionsQueries.insert(
            transactionId = "tx-1",
            type = "Spend",
            amount = 100_00L,
            description = "Almuerzo",
            occurredAt = "2026-05-23T09:33:20",
            categoryId = null,
            accountId = "acc-1",
            createdAt = stamp,
            updatedAt = stamp,
        )
    }

    private fun insertTemplate(stamp: Long) {
        db.recurring_movementsQueries.insert(
            id = "rec-1",
            name = "Alquiler",
            type = "Spend",
            amount = 1200_00L,
            description = "Depa",
            categoryId = null,
            accountId = "acc-1",
            frequency = "Monthly",
            dayOfMonth = 5L,
            isActive = 1L,
            lastConfirmedPeriod = null,
            createdAt = stamp,
            updatedAt = stamp,
        )
    }

    private fun insertLoan(stamp: Long) {
        db.loansQueries.insert(
            loanId = "loan-1",
            personName = "Rosa",
            personKey = "rosa",
            principal = 300_00L,
            interestBps = 0L,
            totalDue = 300_00L,
            note = "",
            lentAt = "2026-05-23T09:33:20",
            createdAt = stamp,
            updatedAt = stamp,
            direction = "Lent",
        )
    }

    private fun insertLoanPayment(stamp: Long) {
        db.loan_paymentsQueries.insert(
            paymentId = "pay-1",
            loanId = "loan-1",
            amount = 50_00L,
            method = "Cash",
            paidAt = "2026-05-24T09:33:20",
            note = "",
            createdAt = stamp,
            updatedAt = stamp,
        )
    }

    private fun insertMonthlyLimit(stamp: Long) {
        db.monthly_limitsQueries.insertOrIgnore(
            month = "2026-12",
            amount = 1500_00L,
            createdAt = stamp,
            updatedAt = stamp,
        )
    }
}
