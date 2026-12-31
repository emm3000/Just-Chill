package com.emm.justchill.core.database.backup

import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.shared.refuseInsertsInto
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.recurring.Frequency
import com.emm.justchill.core.domain.recurring.RecurringMovement
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.RecurringMovementId
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class SqlDelightSnapshotStoreTest {

    private lateinit var driver: SqlDriver
    private lateinit var db: JustChillDatabase
    private lateinit var store: SqlDelightSnapshotStore

    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-08-14T00:00:00Z")
    }

    private val restoredAt: Long = Instant.parse("2026-08-14T00:00:00Z").toEpochMilliseconds()

    private val cashAccount = Account(
        accountId = AccountId("acc-1"),
        name = "Yape",
        type = AccountType.Cash,
    )

    private val spendCategory = Category(
        categoryId = CategoryId("cat-1"),
        name = "Comida",
        icon = "work",
        color = "#00FF00",
        categoryType = CategoryType.Spend,
    )

    private val lunch = Transaction(
        transactionId = TransactionId("tx-1"),
        type = TransactionType.Spend,
        amount = Money(100_00L),
        description = "Almuerzo",
        occurredAt = LocalDateTime(2026, 5, 23, 9, 33, 20),
        accountId = AccountId("acc-1"),
        categoryId = CategoryId("cat-1"),
    )

    private val rent = RecurringMovement(
        id = RecurringMovementId("rec-1"),
        name = "Alquiler",
        type = TransactionType.Spend,
        amount = Money(1200_00L),
        description = "Depa",
        categoryId = CategoryId("cat-1"),
        accountId = AccountId("acc-1"),
        frequency = Frequency.Monthly,
        dayOfMonth = 5,
        isActive = true,
        lastConfirmedPeriod = null,
        createdAt = 10L,
    )

    private val loanToRosa = Loan(
        id = LoanId("loan-1"),
        personName = "Rosa",
        personKey = "rosa",
        principal = Money(300_00L),
        interestBps = 0,
        totalDue = Money(300_00L),
        note = "",
        lentAt = LocalDateTime(2026, 5, 23, 9, 33, 20),
    )

    private val rosaPayment = LoanPayment(
        id = LoanPaymentId("pay-1"),
        loanId = LoanId("loan-1"),
        amount = Money(50_00L),
        method = PaymentMethod.Cash,
        paidAt = LocalDateTime(2026, 5, 24, 9, 33, 20),
        note = "",
    )

    private val loanFromBeto = Loan(
        id = LoanId("loan-2"),
        personName = "Beto",
        personKey = "beto",
        principal = Money(400_00L),
        interestBps = 0,
        totalDue = Money(400_00L),
        note = "",
        lentAt = LocalDateTime(2026, 5, 25, 9, 33, 20),
        direction = LoanDirection.Borrowed,
    )

    private val paymentToBeto = LoanPayment(
        id = LoanPaymentId("pay-2"),
        loanId = LoanId("loan-2"),
        amount = Money(70_00L),
        method = PaymentMethod.Transfer,
        paidAt = LocalDateTime(2026, 5, 26, 9, 33, 20),
        note = "",
    )

    private val novemberLimit = MonthlyLimit(YearMonth(2026, Month.NOVEMBER), Money(1500_00L))

    private val decemberRemoval = MonthlyLimit(YearMonth(2026, Month.DECEMBER), amount = null)

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        JustChillDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        db = JustChillDatabase(driver)
        store = SqlDelightSnapshotStore(ledger = LedgerDatabase(db, Dispatchers.Unconfined), clock = clock)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `export reads every live table`() = runTest {
        store.replaceAllWith(fullSnapshot())

        val exported: LocalSnapshot = store.export()

        assertEquals(listOf(cashAccount), exported.accounts)
        assertEquals(listOf(spendCategory), exported.categories)
        assertEquals(listOf(lunch), exported.transactions)
        assertEquals(listOf(rent), exported.recurringMovements)
        assertEquals(listOf(loanToRosa, loanFromBeto), exported.loans)
        assertEquals(listOf(rosaPayment, paymentToBeto), exported.loanPayments)
        assertEquals(listOf(novemberLimit, decemberRemoval), exported.monthlyLimits)
    }

    @Test
    fun `restore counts every row it wrote`() = runTest {
        val stats: ImportStats = store.replaceAllWith(fullSnapshot())

        assertEquals(
            ImportStats(
                accounts = 1,
                categories = 1,
                transactions = 1,
                recurring = 1,
                loans = 2,
                loanPayments = 2,
                monthlyLimits = 2,
            ),
            stats,
        )
    }

    @Test
    fun `the ledger that was read is replaced`() = runTest {
        store.replaceAllWith(fullSnapshot())
        val read: LocalSnapshot = store.export()

        store.restore(snapshotWithOnlyOneLimit(), replacing = read)

        assertEquals(restoredAt, store.latestLocalChangeAt())
        assertEquals(snapshotWithOnlyOneLimit(), store.export())
    }

    @Test
    fun `a movement saved after the read keeps the ledger as it is`() = runTest {
        store.replaceAllWith(fullSnapshot())
        val read: LocalSnapshot = store.export()
        db.transactionsQueries.insert(
            transactionId = "just-saved",
            type = "Spend",
            amount = 500L,
            description = "",
            occurredAt = "2026-08-14T10:00:00",
            categoryId = null,
            accountId = "acc-1",
            createdAt = restoredAt,
            updatedAt = restoredAt,
        )
        val current: LocalSnapshot = store.export()

        assertNull(store.restore(snapshotWithOnlyOneLimit(), replacing = read))

        assertEquals(2, current.transactions.size)
        assertEquals(current, store.export())
    }

    @Test
    fun `a movement deleted after the read keeps the ledger as it is`() = runTest {
        store.replaceAllWith(fullSnapshot())
        val read: LocalSnapshot = store.export()
        db.transactionsQueries.softDelete(deletedAt = restoredAt, updatedAt = restoredAt, transactionId = "tx-1")

        assertNull(store.restore(fullSnapshot(), replacing = read))

        assertTrue(store.export().transactions.isEmpty())
    }

    @Test
    fun `an amount corrected after the read keeps the ledger as it is`() = runTest {
        store.replaceAllWith(fullSnapshot())
        val read: LocalSnapshot = store.export()
        db.transactionsQueries.updateAmount(amount = 700L, updatedAt = restoredAt, transactionId = "tx-1")

        assertNull(store.restore(fullSnapshot(), replacing = read))

        assertEquals(Money(700L), store.export().transactions.single().amount)
    }

    @Test
    fun `a movement saved again as it was does not stop the restore`() = runTest {
        store.replaceAllWith(fullSnapshot())
        val read: LocalSnapshot = store.export()
        db.transactionsQueries.updateAmount(
            amount = lunch.amount.cents,
            updatedAt = restoredAt + 1,
            transactionId = "tx-1",
        )

        assertNotNull(store.restore(snapshotWithOnlyOneLimit(), replacing = read))
    }

    @Test
    fun `a movement saved while the restore reads the ledger is a local change`() = runTest {
        store.replaceAllWith(fullSnapshot())
        val read: LocalSnapshot = store.export()
        var now: Instant = clock.now()
        val movingClock: Clock = object : Clock {
            override fun now(): Instant = now
        }
        val slowDriver = DriverWatchingReads(driver) { now += 1.seconds }
        val slowLedger = LedgerDatabase(JustChillDatabase(slowDriver), Dispatchers.Unconfined)

        val savedAt: Long = (clock.now() + 1.seconds).toEpochMilliseconds()

        assertNotNull(SqlDelightSnapshotStore(slowLedger, movingClock).restore(fullSnapshot(), replacing = read))
        db.transactionsQueries.insert(
            transactionId = "saved-meanwhile",
            type = "Spend",
            amount = 500L,
            description = "",
            occurredAt = "2026-08-14T10:00:00",
            categoryId = null,
            accountId = "acc-1",
            createdAt = savedAt,
            updatedAt = savedAt,
        )

        assertEquals(savedAt, store.latestLocalChangeAt())
    }

    @Test
    fun `a ledger read just before the restore begins is older than what it restores`() = runTest {
        store.replaceAllWith(fullSnapshot())
        val read: LocalSnapshot = store.export()
        var now: Instant = clock.now()
        val movingClock: Clock = object : Clock {
            override fun now(): Instant = now
        }
        var uploadReadAt: Instant? = null
        val driverWithAnUpload = DriverWatchingBegins(driver) {
            now += 1.seconds
            uploadReadAt = now
        }
        val ledger = LedgerDatabase(JustChillDatabase(driverWithAnUpload), Dispatchers.Unconfined)

        assertNotNull(SqlDelightSnapshotStore(ledger, movingClock).restore(fullSnapshot(), replacing = read))

        assertEquals(uploadReadAt?.toEpochMilliseconds(), store.latestLocalChangeAt())
    }

    @Test
    fun `restore replaces the rows already on the device`() = runTest {
        store.replaceAllWith(fullSnapshot())

        val otherAccount = cashAccount.copy(accountId = AccountId("acc-2"), name = "BCP")
        store.replaceAllWith(fullSnapshot().copy(accounts = listOf(otherAccount), transactions = emptyList()))

        val exported: LocalSnapshot = store.export()
        assertEquals(listOf(otherAccount), exported.accounts)
        assertTrue(exported.transactions.isEmpty())
    }

    @Test
    fun `a table the snapshot does not carry keeps its rows`() = runTest {
        store.replaceAllWith(fullSnapshot())

        store.replaceAllWith(
            fullSnapshot().copy(
                recurringMovements = null,
                loanDirections = emptySet(),
                loans = emptyList(),
                loanPayments = emptyList(),
            ),
        )

        val exported: LocalSnapshot = store.export()
        assertEquals(listOf(rent), exported.recurringMovements)
        assertEquals(listOf(loanToRosa, loanFromBeto), exported.loans)
        assertEquals(listOf(rosaPayment, paymentToBeto), exported.loanPayments)
    }

    @Test
    fun `a table the snapshot carries empty is emptied`() = runTest {
        store.replaceAllWith(fullSnapshot())

        val stats: ImportStats =
            store.replaceAllWith(fullSnapshot().copy(loans = emptyList(), loanPayments = emptyList()))

        assertEquals(0, stats.loans)
        assertTrue(store.export().loans.isEmpty())
    }

    @Test
    fun `a snapshot without limits leaves the ones on the device alone`() = runTest {
        store.replaceAllWith(fullSnapshot())

        store.replaceAllWith(fullSnapshot().copy(monthlyLimits = null))

        assertEquals(listOf(novemberLimit, decemberRemoval), store.export().monthlyLimits)
    }

    @Test
    fun `a snapshot with an empty limits section empties them`() = runTest {
        store.replaceAllWith(fullSnapshot())

        store.replaceAllWith(fullSnapshot().copy(monthlyLimits = emptyList()))

        assertEquals(emptyList(), store.export().monthlyLimits)
    }

    @Test
    fun `a limit already on the device takes the amount of the snapshot`() = runTest {
        store.replaceAllWith(fullSnapshot())
        val higherLimit: MonthlyLimit = novemberLimit.copy(amount = Money(2000_00L))

        store.replaceAllWith(fullSnapshot().copy(monthlyLimits = listOf(higherLimit)))

        assertEquals(listOf(higherLimit), store.export().monthlyLimits)
    }

    @Test
    fun `a restore that fails on the limits leaves every table as it was`() = runTest {
        store.replaceAllWith(fullSnapshot())
        driver.refuseInsertsInto("monthly_limits")

        assertFailsWith<DomainException> { store.replaceAllWith(snapshotWithOnlyOneLimit()) }

        assertEquals(fullSnapshot(), store.export())
    }

    @Test
    fun `a restore that fails on the loans leaves every table as it was`() = runTest {
        store.replaceAllWith(fullSnapshot())
        driver.refuseInsertsInto("loans")

        assertFailsWith<DomainException> { store.replaceAllWith(snapshotWithOnlyTheLentLoan()) }

        assertEquals(fullSnapshot(), store.export())
    }

    @Test
    fun `a restore that fails on the payments leaves every table as it was`() = runTest {
        store.replaceAllWith(fullSnapshot())
        driver.refuseInsertsInto("loan_payments")

        assertFailsWith<DomainException> { store.replaceAllWith(snapshotWithOnlyTheLentLoan()) }

        assertEquals(fullSnapshot(), store.export())
    }

    @Test
    fun `a transaction whose category changed type restores without a category`() = runTest {
        val incomeCategory = spendCategory.copy(categoryType = CategoryType.Income)

        store.replaceAllWith(fullSnapshot().copy(categories = listOf(incomeCategory)))

        assertNull(store.export().transactions.single().categoryId)
    }

    @Test
    fun `a payment whose loan the snapshot dropped is neither written nor counted`() = runTest {
        val stats: ImportStats = store.replaceAllWith(fullSnapshot().copy(loans = emptyList()))

        assertEquals(0, stats.loanPayments)
        assertTrue(store.export().loanPayments.isEmpty())
    }

    @Test
    fun `a template whose account the snapshot dropped is neither written nor counted`() = runTest {
        val orphanTemplate: RecurringMovement =
            rent.copy(id = RecurringMovementId("rec-gone"), accountId = AccountId("acc-gone"))

        val stats: ImportStats =
            store.replaceAllWith(fullSnapshot().copy(recurringMovements = listOf(rent, orphanTemplate)))

        assertEquals(1, stats.recurring)
        assertEquals(listOf(rent), store.export().recurringMovements)
        assertEquals(0L, recurringRowCount(orphanTemplate.id))
    }

    @Test
    fun `a template on an account the device tombstoned stays deleted when the snapshot drops it`() = runTest {
        val goneAccount: Account = cashAccount.copy(accountId = AccountId("acc-gone"), name = "BCP")
        val orphanTemplate: RecurringMovement =
            rent.copy(id = RecurringMovementId("rec-gone"), accountId = goneAccount.accountId)
        val snapshotWithOrphan: LocalSnapshot =
            fullSnapshot().copy(recurringMovements = listOf(rent, orphanTemplate))
        store.replaceAllWith(snapshotWithOrphan.copy(accounts = listOf(cashAccount, goneAccount)))
        db.accountsQueries.softDelete(deletedAt = 1L, updatedAt = 1L, accountId = goneAccount.accountId.value)

        store.replaceAllWith(snapshotWithOrphan)

        assertNull(db.recurring_movementsQueries.find(orphanTemplate.id.value).executeAsOneOrNull())
    }

    @Test
    fun `restore stamps every row with the injected clock`() = runTest {
        store.replaceAllWith(fullSnapshot())

        assertEquals(restoredAt, db.accountsQueries.all().executeAsOne().updatedAt)
    }

    @Test
    fun `a restored account carries the ledger's only currency, whatever the file held`() = runTest {
        db.accountsQueries.insert(
            accountId = "acc-1",
            name = "Yape",
            type = "Cash",
            currency = "USD",
            updatedAt = 1L,
            createdAt = 1L,
        )

        store.replaceAllWith(fullSnapshot())

        assertEquals("PEN", db.accountsQueries.all().executeAsOne().currency)
    }

    @Test
    fun `latestLocalChangeAt is null on an empty database`() = runTest {
        assertNull(store.latestLocalChangeAt())
    }

    @Test
    fun `latestLocalChangeAt is the newest write across every table`() = runTest {
        store.replaceAllWith(fullSnapshot())

        assertEquals(restoredAt, store.latestLocalChangeAt())
    }

    private fun fullSnapshot(): LocalSnapshot = LocalSnapshot(
        accounts = listOf(cashAccount),
        categories = listOf(spendCategory),
        transactions = listOf(lunch),
        recurringMovements = listOf(rent),
        loanDirections = LoanDirection.entries.toSet(),
        loans = listOf(loanToRosa, loanFromBeto),
        loanPayments = listOf(rosaPayment, paymentToBeto),
        monthlyLimits = listOf(novemberLimit, decemberRemoval),
    )

    private fun snapshotWithOnlyOneLimit(): LocalSnapshot = LocalSnapshot(
        accounts = emptyList(),
        categories = emptyList(),
        transactions = emptyList(),
        recurringMovements = emptyList(),
        loanDirections = LoanDirection.entries.toSet(),
        loans = emptyList(),
        loanPayments = emptyList(),
        monthlyLimits = listOf(novemberLimit),
    )

    private fun snapshotWithOnlyTheLentLoan(): LocalSnapshot = LocalSnapshot(
        accounts = emptyList(),
        categories = emptyList(),
        transactions = emptyList(),
        recurringMovements = emptyList(),
        loanDirections = setOf(LoanDirection.Lent),
        loans = listOf(loanToRosa),
        loanPayments = listOf(rosaPayment),
        monthlyLimits = emptyList(),
    )

    private fun recurringRowCount(id: RecurringMovementId): Long = driver.executeQuery(
        identifier = null,
        sql = "SELECT COUNT(*) FROM recurring_movements WHERE id = ?",
        mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) else null) },
        parameters = 1,
        binders = { bindString(0, id.value) },
    ).value ?: 0L
}

private class DriverWatchingBegins(private val driver: SqlDriver, private val onBegin: () -> Unit) :
    SqlDriver by driver {

    override fun newTransaction(): QueryResult<Transacter.Transaction> {
        onBegin()
        return driver.newTransaction()
    }
}

private class DriverWatchingReads(private val driver: SqlDriver, private val onRead: () -> Unit) : SqlDriver by driver {

    override fun <R> executeQuery(
        identifier: Int?,
        sql: String,
        mapper: (SqlCursor) -> QueryResult<R>,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<R> {
        onRead()
        return driver.executeQuery(identifier, sql, mapper, parameters, binders)
    }
}
