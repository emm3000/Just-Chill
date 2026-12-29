package com.emm.justchill.core.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.emm.justchill.core.database.loan.DefaultLoanRepository
import com.emm.justchill.core.database.loan.DefaultPersonBalanceRepository
import com.emm.justchill.core.database.loan.DefaultPersonLoansRepository
import com.emm.justchill.core.database.loan.LoanLocalDataSource
import com.emm.justchill.core.database.loan.PersonBalanceLocalDataSource
import com.emm.justchill.core.database.loan.PersonLoansLocalDataSource
import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.domain.loan.PersonLoansRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.time.Clock

private val accountsTableV7: String = """
    CREATE TABLE accounts (
        accountId  TEXT NOT NULL PRIMARY KEY,
        name       TEXT NOT NULL,
        type       TEXT NOT NULL DEFAULT 'Bank',
        currency   TEXT NOT NULL DEFAULT 'PEN',
        updatedAt  INTEGER NOT NULL,
        createdAt  INTEGER NOT NULL,
        userId     TEXT,
        deletedAt  INTEGER,
        syncState  TEXT NOT NULL DEFAULT 'Pending'
    )
""".trimIndent()

private val categoriesTableV7: String = """
    CREATE TABLE categories (
        categoryId    TEXT NOT NULL PRIMARY KEY,
        name          TEXT NOT NULL,
        icon          TEXT NOT NULL,
        color         TEXT NOT NULL,
        categoryType  TEXT NOT NULL,
        isDefault     INTEGER NOT NULL DEFAULT 0,
        updatedAt     INTEGER NOT NULL,
        createdAt     INTEGER NOT NULL,
        userId        TEXT,
        deletedAt     INTEGER,
        syncState     TEXT NOT NULL DEFAULT 'Pending'
    )
""".trimIndent()

private val transactionsTableV7: String = """
    CREATE TABLE transactions (
        transactionId  TEXT NOT NULL PRIMARY KEY,
        type           TEXT NOT NULL,
        amount         INTEGER NOT NULL,
        description    TEXT NOT NULL DEFAULT '',
        occurredAt     TEXT NOT NULL,
        categoryId     TEXT,
        accountId      TEXT NOT NULL REFERENCES accounts(accountId) ON DELETE RESTRICT,
        createdAt      INTEGER NOT NULL,
        updatedAt      INTEGER NOT NULL,
        userId         TEXT,
        deletedAt      INTEGER,
        syncState      TEXT NOT NULL DEFAULT 'Pending',
        FOREIGN KEY (categoryId, type) REFERENCES categories(categoryId, categoryType)
    )
""".trimIndent()

private val loansTableV7: String = """
    CREATE TABLE loans (
        loanId      TEXT NOT NULL PRIMARY KEY,
        personName  TEXT NOT NULL,
        personKey   TEXT NOT NULL,
        principal   INTEGER NOT NULL,
        interestBps INTEGER NOT NULL DEFAULT 0,
        totalDue    INTEGER NOT NULL,
        note        TEXT NOT NULL DEFAULT '',
        -- `lentAt` is ISO local date-time text with no offset, like `transactions.occurredAt` — not epoch millis.
        lentAt      TEXT NOT NULL,
        createdAt   INTEGER NOT NULL,
        updatedAt   INTEGER NOT NULL,
        userId      TEXT,
        deletedAt   INTEGER,
        syncState   TEXT NOT NULL DEFAULT 'Pending'
    )
""".trimIndent()

private val recurringMovementsTableV7: String = """
    CREATE TABLE recurring_movements (
        id                  TEXT NOT NULL PRIMARY KEY,
        name                TEXT NOT NULL,
        type                TEXT NOT NULL,
        amount              INTEGER,
        description         TEXT NOT NULL DEFAULT '',
        categoryId          TEXT,
        accountId           TEXT NOT NULL REFERENCES accounts(accountId) ON DELETE RESTRICT,
        frequency           TEXT NOT NULL DEFAULT 'Monthly',
        dayOfMonth          INTEGER NOT NULL,
        isActive            INTEGER NOT NULL DEFAULT 1,
        lastConfirmedPeriod TEXT,
        createdAt           INTEGER NOT NULL,
        updatedAt           INTEGER NOT NULL,
        userId              TEXT,
        deletedAt           INTEGER,
        syncState           TEXT NOT NULL DEFAULT 'Pending',
        FOREIGN KEY (categoryId, type) REFERENCES categories(categoryId, categoryType)
    )
""".trimIndent()

private val loanPaymentsTableV7: String = """
    CREATE TABLE loan_payments (
        paymentId TEXT NOT NULL PRIMARY KEY,
        loanId    TEXT NOT NULL REFERENCES loans(loanId) ON DELETE RESTRICT,
        amount    INTEGER NOT NULL,
        method    TEXT NOT NULL,
        paidAt    TEXT NOT NULL,
        note      TEXT NOT NULL DEFAULT '',
        createdAt INTEGER NOT NULL,
        updatedAt INTEGER NOT NULL,
        userId    TEXT,
        deletedAt INTEGER,
        syncState TEXT NOT NULL DEFAULT 'Pending'
    )
""".trimIndent()

private val monthlyLimitsTableV7: String = """
    CREATE TABLE monthly_limits (
        month     TEXT NOT NULL PRIMARY KEY,
        amount    INTEGER,
        createdAt INTEGER NOT NULL,
        updatedAt INTEGER NOT NULL,
        deletedAt INTEGER
    )
""".trimIndent()

private val indexesV7: List<String> = listOf(
    "CREATE INDEX accounts_syncstate_idx ON accounts(syncState)",
    "CREATE INDEX accounts_user_deleted_idx ON accounts(userId, deletedAt)",
    "CREATE INDEX categories_type_idx ON categories(categoryType)",
    "CREATE UNIQUE INDEX categories_id_type_uidx ON categories(categoryId, categoryType)",
    "CREATE INDEX categories_syncstate_idx ON categories(syncState)",
    "CREATE INDEX categories_user_deleted_idx ON categories(userId, deletedAt)",
    "CREATE INDEX transactions_account_idx ON transactions(accountId)",
    "CREATE INDEX transactions_occurred_idx ON transactions(occurredAt)",
    "CREATE INDEX transactions_category_idx ON transactions(categoryId)",
    "CREATE INDEX transactions_syncstate_idx ON transactions(syncState)",
    "CREATE INDEX transactions_user_deleted_idx ON transactions(userId, deletedAt)",
    "CREATE INDEX loans_person_idx ON loans(personKey)",
    "CREATE INDEX loans_user_deleted_idx ON loans(userId, deletedAt)",
    "CREATE INDEX recurring_active_idx ON recurring_movements(isActive, name)",
    "CREATE INDEX recurring_movements_syncstate_idx ON recurring_movements(syncState)",
    "CREATE INDEX recurring_movements_user_deleted_idx ON recurring_movements(userId, deletedAt)",
    "CREATE INDEX loan_payments_loan_idx ON loan_payments(loanId)",
    "CREATE INDEX loan_payments_user_deleted_idx ON loan_payments(userId, deletedAt)",
)

private val schemaStatementsV7: List<String> = listOf(
    accountsTableV7,
    categoriesTableV7,
    transactionsTableV7,
    loansTableV7,
    recurringMovementsTableV7,
    loanPaymentsTableV7,
    monthlyLimitsTableV7,
) + indexesV7

private val rowsV7: List<String> = listOf(
    """
    INSERT INTO accounts(accountId, name, type, currency, updatedAt, createdAt)
    VALUES ('A1', 'BCP', 'Bank', 'PEN', 2000, 1000)
    """,
    """
    INSERT INTO categories(categoryId, name, icon, color, categoryType, updatedAt, createdAt)
    VALUES ('C1', 'Comida', 'food', 'orange', 'Spend', 2000, 1000)
    """,
    """
    INSERT INTO transactions(
        transactionId, type, amount, description, occurredAt, categoryId, accountId, createdAt, updatedAt
    )
    VALUES ('T1', 'Spend', 4550, 'Almuerzo', '2026-08-10T21:47:33', 'C1', 'A1', 1000, 2000)
    """,
    """
    INSERT INTO recurring_movements(id, name, type, amount, categoryId, accountId, dayOfMonth, createdAt, updatedAt)
    VALUES ('R1', 'Alquiler', 'Spend', 120000, 'C1', 'A1', 5, 1000, 2000)
    """,
    """
    INSERT INTO loans(
        loanId, personName, personKey, principal, interestBps, totalDue, note, lentAt, createdAt, updatedAt
    )
    VALUES ('L1', 'Ana', 'ana', 50000, 1000, 55000, 'Pasaje', '2026-08-20T09:30:00', 1000, 2000)
    """,
    """
    INSERT INTO loan_payments(paymentId, loanId, amount, method, paidAt, note, createdAt, updatedAt)
    VALUES ('P1', 'L1', 20000, 'Cash', '2026-08-21T18:00:00', 'Primera parte', 1000, 2000)
    """,
    """
    INSERT INTO monthly_limits(month, amount, createdAt, updatedAt) VALUES ('2026-08', 150000, 1000, 2000)
    """,
)

private val tablesV7: List<String> =
    listOf("accounts", "categories", "transactions", "recurring_movements", "loans", "loan_payments", "monthly_limits")

@RunWith(AndroidJUnit4::class)
class MigrationV7ToV8Test {

    private lateinit var driver: AndroidSqliteDriver
    private lateinit var loans: LoanRepository
    private lateinit var balances: PersonBalanceRepository
    private lateinit var personLoans: PersonLoansRepository

    private val oldDebt = Loan(
        id = LoanId("L1"),
        personName = "Ana",
        personKey = "ana",
        principal = Money(50_000L),
        interestBps = 1_000,
        totalDue = Money(55_000L),
        note = "Pasaje",
        lentAt = LocalDateTime(2026, Month.AUGUST, 20, 9, 30),
        direction = LoanDirection.Lent,
    )

    private val schemaV7: SqlSchema<QueryResult.Value<Unit>> = object : SqlSchema<QueryResult.Value<Unit>> {
        override val version: Long = 7

        override fun create(driver: SqlDriver): QueryResult.Value<Unit> {
            schemaStatementsV7.forEach { statement: String -> driver.execute(null, statement, 0) }
            return QueryResult.Unit
        }

        override fun migrate(
            driver: SqlDriver,
            oldVersion: Long,
            newVersion: Long,
            vararg callbacks: AfterVersion,
        ): QueryResult.Value<Unit> = QueryResult.Unit
    }

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        driver = AndroidSqliteDriver(
            schema = schemaV7,
            context = context,
            name = null,
            callback = object : AndroidSqliteDriver.Callback(schema = schemaV7) {
                override fun onOpen(db: SupportSQLiteDatabase) {
                    db.setForeignKeyConstraintsEnabled(true)
                }
            },
        )
        val ledger = LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined)
        loans = DefaultLoanRepository(LoanLocalDataSource(ledger, Clock.System))
        balances = DefaultPersonBalanceRepository(PersonBalanceLocalDataSource(ledger))
        personLoans = DefaultPersonLoansRepository(PersonLoansLocalDataSource(ledger))
        rowsV7.forEach { row: String -> driver.execute(null, row, 0) }
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun migration_v7_to_current_keeps_every_column_of_every_row() {
        val columnsBefore: Map<String, List<String>> = tablesV7.associateWith(::columnsOf)
        val rowsBefore: Map<String, List<List<String?>>> = storedRows(columnsBefore)

        migrate()

        assertEquals(rowsBefore, storedRows(columnsBefore))
        assertEquals(tablesV7.associateWith { 1 }, rowsBefore.mapValues { [_, rows: List<List<String?>>] -> rows.size })
    }

    @Test
    fun migration_v7_to_current_leaves_every_other_table_as_it_was() {
        val schemaBefore: List<List<String?>> = storedSchemaWithoutLoans()

        migrate()

        assertEquals(schemaBefore, storedSchemaWithoutLoans())
    }

    @Test
    fun migration_v7_to_current_adds_the_direction_last_in_loans() {
        val columnsBefore: List<String> = columnsOf("loans")

        migrate()

        assertEquals(columnsBefore + "direction", columnsOf("loans"))
    }

    @Test
    fun migration_v7_to_current_reads_an_old_debt_as_lent() = runBlocking {
        migrate()

        assertEquals(oldDebt, loans.byId(oldDebt.id).first())
    }

    @Test
    fun migration_v7_to_current_keeps_an_old_debt_in_what_its_person_owes() = runBlocking {
        migrate()

        assertEquals(
            listOf(
                DirectedPersonBalance(
                    personKey = "ana",
                    personName = "Ana",
                    direction = LoanDirection.Lent,
                    status = PersonBalanceStatus.Open(Money(35_000L), since = LocalDate(2026, Month.AUGUST, 20)),
                ),
            ),
            balances.balancesInBothDirections().first(),
        )
    }

    @Test
    fun migration_v7_to_current_keeps_an_old_debt_in_the_list_of_its_person() = runBlocking {
        migrate()

        assertEquals(
            listOf(LoanBalance(oldDebt, Money(20_000L))),
            personLoans.loansInBothDirections("ana").first().map { it.balance },
        )
    }

    @Test
    fun migration_v7_to_current_takes_a_borrowed_debt() = runBlocking {
        migrate()
        val borrowed: Loan = oldDebt.copy(id = LoanId("L2"), direction = LoanDirection.Borrowed)

        loans.create(borrowed)

        assertEquals(borrowed, loans.byId(borrowed.id).first())
    }

    private fun migrate() {
        JustChillDatabase.Schema.migrate(driver, oldVersion = 7, newVersion = JustChillDatabase.Schema.version)
    }

    private fun columnsOf(table: String): List<String> =
        query("SELECT name FROM pragma_table_info('$table') ORDER BY cid", columnCount = 1).flatten().filterNotNull()

    private fun storedRows(columns: Map<String, List<String>>): Map<String, List<List<String?>>> =
        columns.mapValues { [table: String, names: List<String>] ->
            query("SELECT ${names.joinToString()} FROM $table", names.size)
        }

    private fun storedSchemaWithoutLoans(): List<List<String?>> {
        val names: String = tablesV7.joinToString { table: String -> "'$table'" }
        return query(
            "SELECT name, sql FROM sqlite_master WHERE tbl_name IN ($names) AND name <> 'loans' ORDER BY name",
            columnCount = 2,
        )
    }

    private fun query(sql: String, columnCount: Int): List<List<String?>> = driver.executeQuery(
        identifier = null,
        sql = sql,
        mapper = { cursor: SqlCursor ->
            val rows: MutableList<List<String?>> = mutableListOf()
            while (cursor.next().value) rows += List(columnCount) { column: Int -> cursor.getString(column) }
            QueryResult.Value(rows.toList())
        },
        parameters = 0,
    ).value
}
