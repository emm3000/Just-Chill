package com.emm.justchill.core.database.shared

import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.account.AccountLocalDataSource
import com.emm.justchill.core.database.account.DefaultAccountRepository
import com.emm.justchill.core.database.category.CategoryLocalDataSource
import com.emm.justchill.core.database.category.CategoryUsageLocalDataSource
import com.emm.justchill.core.database.category.DefaultCategoryRepository
import com.emm.justchill.core.database.category.DefaultCategoryUsageRepository
import com.emm.justchill.core.database.category.DefaultMovementCountsRepository
import com.emm.justchill.core.database.category.MovementCountsLocalDataSource
import com.emm.justchill.core.database.loan.DefaultLoanPaymentRepository
import com.emm.justchill.core.database.loan.DefaultLoanRepository
import com.emm.justchill.core.database.loan.LoanLocalDataSource
import com.emm.justchill.core.database.loan.LoanPaymentLocalDataSource
import com.emm.justchill.core.database.transaction.DefaultTransactionRepository
import com.emm.justchill.core.database.transaction.DefaultTransactionStatsRepository
import com.emm.justchill.core.database.transaction.DefaultTransactionUndoRepository
import com.emm.justchill.core.database.transaction.TransactionLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionStatsLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionUndoLocalDataSource
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.category.CategoryUsageRepository
import com.emm.justchill.core.domain.category.MovementCountsRepository
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.robolectric.RuntimeEnvironment
import kotlin.time.Clock
import kotlin.time.Instant

internal class StoredLedger {

    private val frozenClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-27T15:00:00Z")
    }

    private val driver: AndroidSqliteDriver =
        AndroidSqliteDriver(JustChillDatabase.Schema, RuntimeEnvironment.getApplication(), name = null)
    private val database: JustChillDatabase = JustChillDatabase(driver)
    private val ledger = LedgerDatabase(database, Dispatchers.Unconfined)

    val accounts: AccountRepository = DefaultAccountRepository(AccountLocalDataSource(ledger, frozenClock))
    val categories: CategoryRepository = DefaultCategoryRepository(CategoryLocalDataSource(ledger, frozenClock))
    val loans: LoanRepository = DefaultLoanRepository(LoanLocalDataSource(ledger, frozenClock))
    val payments: LoanPaymentRepository =
        DefaultLoanPaymentRepository(LoanPaymentLocalDataSource(ledger, frozenClock))
    val transactions: TransactionRepository =
        DefaultTransactionRepository(TransactionLocalDataSource(ledger, frozenClock))
    val transactionUndo: TransactionUndoRepository =
        DefaultTransactionUndoRepository(TransactionUndoLocalDataSource(ledger, frozenClock))
    val movementCounts: MovementCountsRepository =
        DefaultMovementCountsRepository(MovementCountsLocalDataSource(ledger))
    val categoryUsages: CategoryUsageRepository =
        DefaultCategoryUsageRepository(CategoryUsageLocalDataSource(ledger))

    val stats: TransactionStatsRepository =
        DefaultTransactionStatsRepository(TransactionStatsLocalDataSource(ledger))

    val account: AccountUpsert = AccountUpsert(AccountId("yape"), "Yape")
    val category: CategoryUpsert = CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend)
    val categoryUpdate: CategoryUpdate = CategoryUpdate(category.name, category.icon, category.color)
    val loan: Loan = Loan(LoanId("loan-ana"), "Ana", "ana", Money(10_000L), 0, Money(10_000L), "", noon)
    val payment: LoanPayment =
        LoanPayment(LoanPaymentId("payment-1"), loan.id, Money(4_000L), PaymentMethod.Cash, noon, "")
    val lunchId: TransactionId = TransactionId("lunch")
    val lunch: TransactionUpdate = TransactionUpdate(
        type = TransactionType.Spend,
        amount = Money(1_800L),
        description = "Almuerzo",
        accountId = account.accountId,
        categoryId = category.categoryId,
        occurredAt = noon,
    )

    suspend fun save() {
        accounts.create(account)
        categories.create(category)
        transactions.create(
            lunchId,
            TransactionInsert(
                type = lunch.type,
                amount = lunch.amount,
                description = lunch.description,
                categoryId = lunch.categoryId,
                occurredAt = lunch.occurredAt,
                accountId = lunch.accountId,
            ),
        )
        loans.create(loan)
        payments.create(payment)
    }

    fun close() {
        driver.close()
    }

    private companion object {
        val noon: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 20, 12, 0)
    }
}
