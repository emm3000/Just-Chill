package com.emm.justchill.core.database.shared

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.account.AccountLocalDataSource
import com.emm.justchill.core.database.account.AccountMovementCountsLocalDataSource
import com.emm.justchill.core.database.account.DefaultAccountMovementCountsRepository
import com.emm.justchill.core.database.account.DefaultAccountRepository
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.database.category.CategoryLocalDataSource
import com.emm.justchill.core.database.category.DefaultCategoryRepository
import com.emm.justchill.core.database.loan.DefaultLoanPaymentRepository
import com.emm.justchill.core.database.loan.DefaultLoanPaymentUndoRepository
import com.emm.justchill.core.database.loan.DefaultLoanRepository
import com.emm.justchill.core.database.loan.DefaultLoanUndoRepository
import com.emm.justchill.core.database.loan.DefaultPersonPaymentRepository
import com.emm.justchill.core.database.loan.LoanLocalDataSource
import com.emm.justchill.core.database.loan.LoanPaymentLocalDataSource
import com.emm.justchill.core.database.loan.LoanPaymentUndoLocalDataSource
import com.emm.justchill.core.database.loan.LoanUndoLocalDataSource
import com.emm.justchill.core.database.loan.PersonPaymentLocalDataSource
import com.emm.justchill.core.database.split.DefaultSpendSplitRepository
import com.emm.justchill.core.database.split.SpendSplitLocalDataSource
import com.emm.justchill.core.database.transaction.DefaultTransactionRepository
import com.emm.justchill.core.database.transaction.DefaultTransactionUndoRepository
import com.emm.justchill.core.database.transaction.TransactionLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionUndoLocalDataSource
import com.emm.justchill.core.domain.account.AccountMovementCountsRepository
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanPaymentUndoRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.LoanUndoRepository
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.loan.PersonPaymentRepository
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.split.SpendSplitRepository
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

private val tables: List<String> =
    listOf("accounts", "categories", "transactions", "recurring_movements", "loans", "loan_payments", "monthly_limits")

internal class UndoableLedger {

    private var now: Instant = Instant.parse("2026-12-28T15:00:00Z")
    private val clock: Clock = object : Clock {
        override fun now(): Instant = now
    }

    private val driver: WritesOutsideTransactions =
        WritesOutsideTransactions(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also(::createTheSchema))
    private val database: JustChillDatabase = JustChillDatabase(driver)
    private val ledger = LedgerDatabase(database, Dispatchers.Unconfined)

    val accounts: AccountRepository = DefaultAccountRepository(AccountLocalDataSource(ledger, clock))
    val accountCounts: AccountMovementCountsRepository =
        DefaultAccountMovementCountsRepository(AccountMovementCountsLocalDataSource(ledger))
    val categories: CategoryRepository = DefaultCategoryRepository(CategoryLocalDataSource(ledger, clock))
    val transactions: TransactionRepository =
        DefaultTransactionRepository(TransactionLocalDataSource(ledger, clock))
    val loans: LoanRepository = DefaultLoanRepository(LoanLocalDataSource(ledger, clock))
    val payments: LoanPaymentRepository = DefaultLoanPaymentRepository(LoanPaymentLocalDataSource(ledger, clock))
    val personPayments: PersonPaymentRepository =
        DefaultPersonPaymentRepository(PersonPaymentLocalDataSource(ledger, clock))
    val splits: SpendSplitRepository = DefaultSpendSplitRepository(SpendSplitLocalDataSource(ledger, clock))
    val snapshots: SnapshotStore = SqlDelightSnapshotStore(ledger, clock)

    val transactionUndo: TransactionUndoRepository =
        DefaultTransactionUndoRepository(TransactionUndoLocalDataSource(ledger, clock))
    val loanUndo: LoanUndoRepository = DefaultLoanUndoRepository(LoanUndoLocalDataSource(ledger, clock))
    val paymentUndo: LoanPaymentUndoRepository =
        DefaultLoanPaymentUndoRepository(LoanPaymentUndoLocalDataSource(ledger, clock))

    suspend fun saveTheParents() {
        accounts.create(yape)
        accounts.create(cash)
        categories.create(food)
        categories.create(transport)
    }

    fun advance(time: Duration) {
        now += time
    }

    fun execute(sql: String) {
        driver.execute(null, sql, 0)
    }

    fun rows(): Map<String, List<String>> = tables.associateWith(::rowsOf)

    fun liveIds(table: String, idColumn: String): List<String> =
        readTexts("SELECT $idColumn FROM $table WHERE deletedAt IS NULL ORDER BY 1")

    suspend fun assertRefusedWithoutAWrite(name: String, undo: suspend () -> Unit) {
        val before: Map<String, List<String>> = rows()
        assertFailsWith<DomainException.UndoRefused>(name) { undo() }
        assertEquals(before, rows(), name)
    }

    suspend fun assertWritesInOneTransaction(write: suspend () -> Unit) {
        driver.statements.clear()
        write()
        assertEquals(emptyList(), driver.statements.toList())
    }

    fun close() {
        driver.close()
    }

    private fun rowsOf(table: String): List<String> {
        val columns: String = readTexts("SELECT name FROM pragma_table_info('$table')")
            .joinToString(separator = " || '|' || ") { column: String -> "quote($column)" }
        return readTexts("SELECT $columns FROM $table ORDER BY 1")
    }

    private fun readTexts(sql: String): List<String> = driver.executeQuery(
        identifier = null,
        sql = sql,
        mapper = { cursor: SqlCursor ->
            val texts: MutableList<String> = mutableListOf()
            while (cursor.next().value) texts += requireNotNull(cursor.getString(0))
            QueryResult.Value(texts.toList())
        },
        parameters = 0,
    ).value

    companion object {
        private val noon: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 20, 12, 0)

        val yape: AccountUpsert = AccountUpsert(AccountId("yape"), "Yape")
        val cash: AccountUpsert = AccountUpsert(AccountId("cash"), "Efectivo")
        val food: CategoryUpsert = CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend)
        val transport: CategoryUpsert =
            CategoryUpsert(CategoryId("transport"), "Transporte", "car", "blue", CategoryType.Spend)

        val lunchId: TransactionId = TransactionId("lunch")
        val lunch: TransactionInsert = TransactionInsert(
            type = TransactionType.Spend,
            amount = Money(1_800L),
            description = "Almuerzo",
            categoryId = food.categoryId,
            occurredAt = noon,
            accountId = yape.accountId,
        )
        val lunchUpdate: TransactionUpdate = TransactionUpdate(
            type = lunch.type,
            amount = lunch.amount,
            description = lunch.description,
            accountId = lunch.accountId,
            categoryId = lunch.categoryId,
            occurredAt = lunch.occurredAt,
        )

        val anasLoan: Loan = Loan(
            id = LoanId("loan-ana"),
            personName = "Ana",
            personKey = "ana",
            principal = Money(10_000L),
            interestBps = 0,
            totalDue = Money(10_000L),
            note = "Entradas",
            lentAt = noon,
            direction = LoanDirection.Borrowed,
        )
        val anasOtherLoan: Loan = anasLoan.copy(id = LoanId("loan-ana-2"), note = "Pasajes")

        val firstPayment: LoanPayment = paymentOf("payment-1", anasLoan)
        val secondPayment: LoanPayment = paymentOf("payment-2", anasLoan)
        val paymentOfTheOtherLoan: LoanPayment = paymentOf("payment-3", anasOtherLoan)

        private fun paymentOf(id: String, loan: Loan): LoanPayment =
            LoanPayment(LoanPaymentId(id), loan.id, Money(2_000L), PaymentMethod.Cash, noon, "Primera parte")

        private fun createTheSchema(driver: SqlDriver) {
            JustChillDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        }
    }
}
