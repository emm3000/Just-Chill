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
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

private val accountsTableV6: String = """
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

private val categoriesTableV6: String = """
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

private val transactionsTableV6: String = """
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

private val loansTableV6: String = """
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

private val recurringMovementsTableV6: String = """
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

private val loanPaymentsTableV6: String = """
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

private val indexesV6: List<String> = listOf(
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

private val schemaStatementsV6: List<String> = listOf(
    accountsTableV6,
    categoriesTableV6,
    transactionsTableV6,
    loansTableV6,
    recurringMovementsTableV6,
    loanPaymentsTableV6,
) + indexesV6

private val rowsV6: List<String> = listOf(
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
)

private val tablesV6: List<String> =
    listOf("accounts", "categories", "transactions", "recurring_movements", "loans", "loan_payments")

@RunWith(AndroidJUnit4::class)
class MigrationV6ToV7Test {

    private lateinit var driver: AndroidSqliteDriver
    private lateinit var database: JustChillDatabase

    private val schemaV6: SqlSchema<QueryResult.Value<Unit>> = object : SqlSchema<QueryResult.Value<Unit>> {
        override val version: Long = 6

        override fun create(driver: SqlDriver): QueryResult.Value<Unit> {
            schemaStatementsV6.forEach { statement: String -> driver.execute(null, statement, 0) }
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
            schema = schemaV6,
            context = context,
            name = null,
            callback = object : AndroidSqliteDriver.Callback(schema = schemaV6) {
                override fun onOpen(db: SupportSQLiteDatabase) {
                    db.setForeignKeyConstraintsEnabled(true)
                }
            },
        )
        database = JustChillDatabase(driver)
        rowsV6.forEach { row: String -> driver.execute(null, row, 0) }
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun migration_v6_to_current_keeps_every_column_of_every_row() {
        val columnsBefore: Map<String, List<String>> = tablesV6.associateWith(::columnsOf)
        val rowsBefore: Map<String, List<List<String?>>> = storedRows(columnsBefore)

        migrate()

        assertEquals(rowsBefore, storedRows(columnsBefore))
        assertEquals(tablesV6.associateWith { 1 }, rowsBefore.mapValues { (_, rows: List<List<String?>>) -> rows.size })
    }

    @Test
    fun migration_v6_to_current_leaves_every_table_but_loans_as_it_was() {
        val schemaBefore: List<List<String?>> = storedSchemaWithoutLoans()

        migrate()

        assertEquals(schemaBefore, storedSchemaWithoutLoans())
    }

    @Test
    fun migration_v6_to_current_starts_without_limits() {
        migrate()

        assertEquals(emptyList(), database.monthly_limitsQueries.all().executeAsList())
    }

    @Test
    fun migration_v6_to_current_takes_a_limit() {
        migrate()

        database.monthly_limitsQueries.insertOrIgnore("2026-12", amount = 150_000L, createdAt = 1L, updatedAt = 2L)

        val expected = Monthly_limits("2026-12", amount = 150_000L, createdAt = 1L, updatedAt = 2L, deletedAt = null)
        assertEquals(expected, database.monthly_limitsQueries.inForceIn("2027-01").executeAsOne())
    }

    private fun migrate() {
        JustChillDatabase.Schema.migrate(driver, oldVersion = 6, newVersion = JustChillDatabase.Schema.version)
    }

    private fun columnsOf(table: String): List<String> =
        query("SELECT name FROM pragma_table_info('$table') ORDER BY cid", columnCount = 1).flatten().filterNotNull()

    private fun storedRows(columns: Map<String, List<String>>): Map<String, List<List<String?>>> =
        columns.mapValues { (table: String, names: List<String>) ->
            query("SELECT ${names.joinToString()} FROM $table", names.size)
        }

    private fun storedSchemaWithoutLoans(): List<List<String?>> {
        val names: String = tablesV6.joinToString { table: String -> "'$table'" }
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
