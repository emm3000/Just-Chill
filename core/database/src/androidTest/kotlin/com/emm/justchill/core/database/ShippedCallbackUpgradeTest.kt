package com.emm.justchill.core.database

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.emm.justchill.core.database.loan.DefaultPersonPaymentRepository
import com.emm.justchill.core.database.loan.PersonPaymentLocalDataSource
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.domain.loan.PersonPaymentRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.io.File
import java.io.InputStream
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock

@RunWith(Parameterized::class)
class ShippedCallbackUpgradeTest(private val writtenVersion: Int) {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName: String = "written-at-v$writtenVersion-${UUID.randomUUID()}.db"

    private lateinit var driver: AndroidSqliteDriver
    private lateinit var database: JustChillDatabase

    @Before
    fun setUp() {
        writeOldDatabase()
        driver = AndroidSqliteDriver(
            schema = JustChillDatabase.Schema,
            context = context,
            name = databaseName,
            callback = installedDatabaseCallback(),
        )
        database = JustChillDatabase(driver)
    }

    @After
    fun tearDown() {
        driver.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun an_old_database_opens_at_the_current_version() {
        assertEquals(writtenVersion.toLong(), storedVersion())

        assertEquals(JustChillDatabase.Schema.version, openedVersion())
    }

    @Test
    fun an_old_database_keeps_its_account() {
        val accounts: List<Accounts> = database.accountsQueries.all().executeAsList()

        assertEquals(
            listOf(
                Accounts(
                    accountId = "A1",
                    name = "BCP",
                    type = "Bank",
                    currency = "PEN",
                    updatedAt = 2_000L,
                    createdAt = 1_000L,
                    userId = null,
                    deletedAt = null,
                    syncState = "Pending",
                ),
            ),
            accounts,
        )
    }

    @Test
    fun an_old_database_keeps_only_its_own_categories() {
        val categories: List<Categories> = database.categoriesQueries.all().executeAsList()

        assertEquals(
            setOf(Triple("C1", "Sueldo", "Income"), Triple("C2", "Comida", "Spend")),
            categories.map { Triple(it.categoryId, it.name, it.categoryType) }.toSet(),
        )
        assertEquals(2, categories.size)
    }

    @Test
    fun an_old_database_keeps_the_relations_of_each_movement() {
        val movements: List<CompleteTransactions> =
            database.transactionsQueries.completeTransactions().executeAsList()

        assertEquals(
            listOf(
                CompleteTransactions(
                    transactionId = "T2",
                    type = "Spend",
                    amount = 4_550L,
                    description = "Almuerzo",
                    occurredAt = "2025-07-31T18:13:20",
                    categoryId = "C2",
                    accountId = "A1",
                    createdAt = 1_000L,
                    updatedAt = 2_000L,
                    userId = null,
                    deletedAt = null,
                    syncState = "Pending",
                    categoryName = "Comida",
                    categoryIcon = "food",
                    categoryColor = "orange",
                    categoryType_ = "Spend",
                    accountName = "BCP",
                ),
                CompleteTransactions(
                    transactionId = "T1",
                    type = "Income",
                    amount = 350_000L,
                    description = "Sueldo julio",
                    occurredAt = "2025-07-31T17:13:20",
                    categoryId = "C1",
                    accountId = "A1",
                    createdAt = 1_000L,
                    updatedAt = 2_000L,
                    userId = null,
                    deletedAt = null,
                    syncState = "Pending",
                    categoryName = "Sueldo",
                    categoryIcon = "salary",
                    categoryColor = "green",
                    categoryType_ = "Income",
                    accountName = "BCP",
                ),
            ),
            movements,
        )
    }

    @Test
    fun an_old_database_keeps_its_recurring_movement() {
        val recurring: Recurring_movements =
            database.recurring_movementsQueries.find("R1").executeAsOne()

        assertEquals("Alquiler", recurring.name)
        assertEquals("Spend", recurring.type)
        assertEquals(120_000L, recurring.amount)
        assertEquals("C2", recurring.categoryId)
        assertEquals("A1", recurring.accountId)
        assertEquals(5L, recurring.dayOfMonth)
        assertEquals("2025-07", recurring.lastConfirmedPeriod)
    }

    @Test
    fun an_upgraded_database_holds_a_loan_with_its_payment() {
        insertLoan()
        insertPayment(loanId = "L1")

        val loan: LoansWithBalance = database.loansQueries.loansWithBalance("ana", "Lent").executeAsOne()
        assertEquals("L1", loan.loanId)
        assertEquals("Ana", loan.personName)
        assertEquals(11_000L, loan.totalDue)
        assertEquals(4_000L, loan.paidSoFar)
        assertEquals(listOf("P1"), database.loan_paymentsQueries.byLoan("L1").executeAsList().map { it.paymentId })
    }

    @Test
    fun an_old_database_reads_its_debt_as_lent() = runBlocking {
        assumeTrue(writtenVersion >= FIRST_VERSION_WITH_LOANS)
        val personPayments: PersonPaymentRepository = DefaultPersonPaymentRepository(
            PersonPaymentLocalDataSource(LedgerDatabase(database, Dispatchers.Unconfined), Clock.System),
        )

        val expected = Loan(
            id = LoanId("L0"),
            personName = "Rosa",
            personKey = "rosa",
            principal = Money(30_000L),
            interestBps = 0,
            totalDue = Money(30_000L),
            note = "",
            lentAt = LocalDateTime(2026, Month.AUGUST, 20, 9, 30),
            direction = LoanDirection.Lent,
        )
        assertEquals(
            LoansWithPerson("rosa", LoanDirection.Lent, listOf(LoanBalance(expected, Money.Zero))),
            personPayments.loansWithPerson("rosa", LoanDirection.Lent).first(),
        )
    }

    @Test
    fun an_upgraded_database_holds_a_monthly_limit() {
        database.monthly_limitsQueries.insertOrIgnore("2026-12", amount = 150_000L, createdAt = 1L, updatedAt = 1L)

        assertEquals(150_000L, database.monthly_limitsQueries.inForceIn("2026-12").executeAsOne().amount)
    }

    @Test
    fun an_upgraded_database_refuses_a_payment_without_its_loan() {
        assertFailsWith<SQLiteConstraintException> { insertPayment(loanId = "missing") }
    }

    @Test
    fun an_upgraded_database_refuses_a_movement_without_its_account() {
        assertFailsWith<SQLiteConstraintException> {
            insertMovement(type = "Spend", categoryId = "C2", accountId = "missing")
        }
    }

    @Test
    fun an_upgraded_database_refuses_a_movement_whose_category_has_another_type() {
        assertFailsWith<SQLiteConstraintException> {
            insertMovement(type = "Spend", categoryId = "C1", accountId = "A1")
        }
    }

    private fun writeOldDatabase() {
        val file: File = context.getDatabasePath(databaseName)
        checkNotNull(file.parentFile).mkdirs()
        val snapshot: InputStream = checkNotNull(javaClass.getResourceAsStream("/$writtenVersion.db")) {
            "$writtenVersion.db is not packaged in the test APK"
        }
        snapshot.use { input -> file.outputStream().use(input::copyTo) }
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { old: SQLiteDatabase ->
            oldRows().forEach(old::execSQL)
            if (writtenVersion >= FIRST_VERSION_WITH_LOANS) old.execSQL(OLD_DEBT)
            old.version = writtenVersion
        }
    }

    private fun oldRows(): List<String> {
        val storesInstants: Boolean = writtenVersion == INSTANT_DATES_VERSION
        val dateColumn: String = if (storesInstants) "date" else "occurredAt"
        val incomeDate: String = if (storesInstants) "1754000000000" else "'2025-07-31T17:13:20'"
        val spendDate: String = if (storesInstants) "1754003600000" else "'2025-07-31T18:13:20'"
        return listOf(
            """
            INSERT INTO accounts(accountId, name, type, currency, updatedAt, createdAt)
            VALUES ('A1', 'BCP', 'Bank', 'PEN', 2000, 1000)
            """,
            """
            INSERT INTO categories(categoryId, name, icon, color, categoryType, updatedAt, createdAt)
            VALUES ('C1', 'Sueldo', 'salary', 'green', 'Income', 2000, 1000),
                   ('C2', 'Comida', 'food', 'orange', 'Spend', 2000, 1000)
            """,
            """
            INSERT INTO transactions(
                transactionId, type, amount, description, $dateColumn, categoryId, accountId, createdAt, updatedAt
            )
            VALUES ('T1', 'Income', 350000, 'Sueldo julio', $incomeDate, 'C1', 'A1', 1000, 2000),
                   ('T2', 'Spend', 4550, 'Almuerzo', $spendDate, 'C2', 'A1', 1000, 2000)
            """,
            """
            INSERT INTO recurring_movements(
                id, name, type, amount, categoryId, accountId, dayOfMonth, lastConfirmedPeriod, createdAt, updatedAt
            )
            VALUES ('R1', 'Alquiler', 'Spend', 120000, 'C2', 'A1', 5, '2025-07', 1000, 2000)
            """,
        )
    }

    private fun storedVersion(): Long {
        val path: String = context.getDatabasePath(databaseName).path
        return SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READONLY)
            .use { stored: SQLiteDatabase -> stored.version.toLong() }
    }

    private fun openedVersion(): Long? = driver.executeQuery(
        identifier = null,
        sql = "PRAGMA user_version",
        mapper = { cursor: SqlCursor ->
            cursor.next()
            QueryResult.Value(cursor.getLong(0))
        },
        parameters = 0,
    ).value

    private fun insertMovement(type: String, categoryId: String, accountId: String) {
        database.transactionsQueries.insert(
            transactionId = "T3",
            type = type,
            amount = 1_000L,
            description = "",
            occurredAt = "2026-08-10T12:00:00",
            categoryId = categoryId,
            accountId = accountId,
            createdAt = 3_000L,
            updatedAt = 3_000L,
        )
    }

    private fun insertLoan() {
        database.loansQueries.insert(
            loanId = "L1",
            personName = "Ana",
            personKey = "ana",
            principal = 10_000L,
            interestBps = 1_000L,
            totalDue = 11_000L,
            note = "",
            lentAt = "2026-08-10T12:00:00",
            createdAt = 3_000L,
            updatedAt = 3_000L,
            direction = "Lent",
        )
    }

    private fun insertPayment(loanId: String) {
        database.loan_paymentsQueries.insert(
            paymentId = "P1",
            loanId = loanId,
            amount = 4_000L,
            method = "Cash",
            paidAt = "2026-08-11T12:00:00",
            note = "",
            createdAt = 3_000L,
            updatedAt = 3_000L,
        )
    }

    companion object {
        private const val OLDEST_SNAPSHOT_VERSION: Int = 3
        private const val INSTANT_DATES_VERSION: Int = 3
        private const val FIRST_VERSION_WITH_LOANS: Int = 6
        private const val OLD_DEBT: String = """
            INSERT INTO loans(loanId, personName, personKey, principal, totalDue, lentAt, createdAt, updatedAt)
            VALUES ('L0', 'Rosa', 'rosa', 30000, 30000, '2026-08-20T09:30:00', 1000, 2000)
            """

        @JvmStatic
        @Parameterized.Parameters(name = "from version {0}")
        fun writtenVersions(): List<Int> {
            val currentVersion: Int = JustChillDatabase.Schema.version.toInt()
            val olderVersions: List<Int> = (OLDEST_SNAPSHOT_VERSION until currentVersion).toList()
            check(olderVersions.isNotEmpty()) {
                "No version from $OLDEST_SNAPSHOT_VERSION is older than the current version $currentVersion"
            }
            return olderVersions
        }
    }
}
