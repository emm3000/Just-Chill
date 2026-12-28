package com.emm.justchill.core.database.backup

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.Loan_payments
import com.emm.justchill.core.database.Loans
import com.emm.justchill.core.database.loan.insert
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

private const val SAVED_AT: Long = 1_000L

class LoanDirectionRestoreTest {

    private lateinit var driver: SqlDriver
    private lateinit var database: JustChillDatabase
    private lateinit var store: SqlDelightSnapshotStore

    private val phoneClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }

    private val lentOnDevice: Loan = loan("lent-on-device", LoanDirection.Lent)
    private val borrowedOnDevice: Loan = loan("borrowed-on-device", LoanDirection.Borrowed)
    private val lentInFile: Loan = loan("lent-in-file", LoanDirection.Lent)
    private val borrowedInFile: Loan = loan("borrowed-in-file", LoanDirection.Borrowed)

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        JustChillDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        database = JustChillDatabase(driver)
        store = SqlDelightSnapshotStore(LedgerDatabase(database, Dispatchers.Unconfined), phoneClock)
        save(lentOnDevice)
        save(borrowedOnDevice)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `a snapshot of lent loans replaces the lent ones`() = runTest {
        store.replaceAllWith(snapshotOf(setOf(LoanDirection.Lent), lentInFile))

        assertEquals(setOf(borrowedOnDevice, lentInFile), store.export().loans.toSet())
    }

    @Test
    fun `a snapshot of lent loans replaces the payments of the lent ones`() = runTest {
        store.replaceAllWith(snapshotOf(setOf(LoanDirection.Lent), lentInFile))

        val expected: Set<LoanPayment> = setOf(paymentOf(borrowedOnDevice), paymentOf(lentInFile))
        assertEquals(expected, store.export().loanPayments.toSet())
    }

    @Test
    fun `a snapshot of lent loans leaves the row of a borrowed one as it was`() = runTest {
        val before: Loans = database.loansQueries.byId(borrowedOnDevice.id.value).executeAsOne()

        store.replaceAllWith(snapshotOf(setOf(LoanDirection.Lent), lentInFile))

        assertEquals(before, database.loansQueries.byId(borrowedOnDevice.id.value).executeAsOne())
    }

    @Test
    fun `a snapshot of lent loans leaves the payment row of a borrowed one as it was`() = runTest {
        val before: Loan_payments = database.loan_paymentsQueries.byLoan(borrowedOnDevice.id.value).executeAsOne()

        store.replaceAllWith(snapshotOf(setOf(LoanDirection.Lent), lentInFile))

        assertEquals(before, database.loan_paymentsQueries.byLoan(borrowedOnDevice.id.value).executeAsOne())
    }

    @Test
    fun `an empty snapshot of lent loans empties only the lent ones`() = runTest {
        store.replaceAllWith(snapshotOf(setOf(LoanDirection.Lent)))

        assertEquals(listOf(borrowedOnDevice), store.export().loans)
    }

    @Test
    fun `a snapshot of both directions replaces both`() = runTest {
        store.replaceAllWith(snapshotOf(LoanDirection.entries.toSet(), lentInFile, borrowedInFile))

        assertEquals(setOf(lentInFile, borrowedInFile), store.export().loans.toSet())
    }

    @Test
    fun `a snapshot of both directions replaces the payments of both`() = runTest {
        store.replaceAllWith(snapshotOf(LoanDirection.entries.toSet(), lentInFile, borrowedInFile))

        val expected: Set<LoanPayment> = setOf(paymentOf(lentInFile), paymentOf(borrowedInFile))
        assertEquals(expected, store.export().loanPayments.toSet())
    }

    @Test
    fun `an empty snapshot of both directions empties both`() = runTest {
        store.replaceAllWith(snapshotOf(LoanDirection.entries.toSet()))

        assertEquals(emptyList(), store.export().loans)
    }

    @Test
    fun `a snapshot older than the loans leaves both directions alone`() = runTest {
        store.replaceAllWith(snapshotOf(emptySet()))

        assertEquals(setOf(lentOnDevice, borrowedOnDevice), store.export().loans.toSet())
    }

    @Test
    fun `a borrowed loan deleted on the device comes back borrowed`() = runTest {
        delete(borrowedOnDevice)

        store.replaceAllWith(snapshotOf(LoanDirection.entries.toSet(), borrowedOnDevice))

        assertEquals(listOf(borrowedOnDevice), store.export().loans)
    }

    @Test
    fun `a restored loan takes the direction of the snapshot over the one in its deleted row`() = runTest {
        delete(lentOnDevice)
        val sameIdBorrowed: Loan = lentOnDevice.copy(direction = LoanDirection.Borrowed)

        store.replaceAllWith(snapshotOf(LoanDirection.entries.toSet(), sameIdBorrowed))

        assertEquals(listOf(sameIdBorrowed), store.export().loans)
    }

    @Test
    fun `the count of a restore leaves out the borrowed loans it did not touch`() = runTest {
        val stats: ImportStats = store.replaceAllWith(snapshotOf(setOf(LoanDirection.Lent), lentInFile)).stats

        assertEquals(listOf(1, 1), listOf(stats.loans, stats.loanPayments))
    }

    private fun save(loan: Loan) {
        database.loansQueries.insert(loan, SAVED_AT)
        val payment: LoanPayment = paymentOf(loan)
        database.loan_paymentsQueries.insert(
            paymentId = payment.id.value,
            loanId = payment.loanId.value,
            amount = payment.amount.cents,
            method = payment.method.name,
            paidAt = "2026-12-21T12:00:00",
            note = payment.note,
            createdAt = SAVED_AT,
            updatedAt = SAVED_AT,
        )
    }

    private fun delete(loan: Loan) {
        database.loansQueries.softDelete(deletedAt = SAVED_AT, updatedAt = SAVED_AT, loanId = loan.id.value)
        database.loan_paymentsQueries.softDeleteByLoan(SAVED_AT, SAVED_AT, loan.id.value)
    }

    private fun snapshotOf(directions: Set<LoanDirection>, vararg loans: Loan): LocalSnapshot = LocalSnapshot(
        accounts = emptyList(),
        categories = emptyList(),
        transactions = emptyList(),
        recurringMovements = null,
        loanDirections = directions,
        loans = loans.toList(),
        loanPayments = loans.map(::paymentOf),
        monthlyLimits = null,
    )

    private fun loan(id: String, direction: LoanDirection): Loan = Loan(
        id = LoanId(id),
        personName = "Ana",
        personKey = "ana",
        principal = Money(10_000L),
        interestBps = 0,
        totalDue = Money(10_000L),
        note = "",
        lentAt = LocalDateTime(2026, Month.DECEMBER, 20, 12, 0),
        direction = direction,
    )

    private fun paymentOf(loan: Loan): LoanPayment = LoanPayment(
        id = LoanPaymentId("payment-of-${loan.id.value}"),
        loanId = loan.id,
        amount = Money(4_000L),
        method = PaymentMethod.Cash,
        paidAt = LocalDateTime(2026, Month.DECEMBER, 21, 12, 0),
        note = "",
    )
}
