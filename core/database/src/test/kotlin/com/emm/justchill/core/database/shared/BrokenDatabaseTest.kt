package com.emm.justchill.core.database.shared

import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.account.AccountLocalDataSource
import com.emm.justchill.core.database.account.AccountMovementCountsLocalDataSource
import com.emm.justchill.core.database.account.DefaultAccountMovementCountsRepository
import com.emm.justchill.core.database.account.DefaultAccountRepository
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.database.category.CategoryLocalDataSource
import com.emm.justchill.core.database.category.CategoryUsageLocalDataSource
import com.emm.justchill.core.database.category.DefaultCategoryRepository
import com.emm.justchill.core.database.category.DefaultCategoryUsageRepository
import com.emm.justchill.core.database.category.DefaultMovementCountsRepository
import com.emm.justchill.core.database.category.MovementCountsLocalDataSource
import com.emm.justchill.core.database.limit.DefaultMonthlyLimitRepository
import com.emm.justchill.core.database.limit.MonthlyLimitLocalDataSource
import com.emm.justchill.core.database.loan.DefaultLoanPaymentRepository
import com.emm.justchill.core.database.loan.DefaultLoanPaymentUndoRepository
import com.emm.justchill.core.database.loan.DefaultLoanRepository
import com.emm.justchill.core.database.loan.DefaultLoanUndoRepository
import com.emm.justchill.core.database.loan.DefaultPersonBalanceRepository
import com.emm.justchill.core.database.loan.DefaultPersonLoansRepository
import com.emm.justchill.core.database.loan.DefaultPersonPaymentRepository
import com.emm.justchill.core.database.loan.LoanLocalDataSource
import com.emm.justchill.core.database.loan.LoanPaymentLocalDataSource
import com.emm.justchill.core.database.loan.LoanPaymentUndoLocalDataSource
import com.emm.justchill.core.database.loan.LoanUndoLocalDataSource
import com.emm.justchill.core.database.loan.PersonBalanceLocalDataSource
import com.emm.justchill.core.database.loan.PersonLoansLocalDataSource
import com.emm.justchill.core.database.loan.PersonPaymentLocalDataSource
import com.emm.justchill.core.database.split.DefaultSpendSplitRepository
import com.emm.justchill.core.database.split.SpendSplitLocalDataSource
import com.emm.justchill.core.database.transaction.DefaultMonthLedgerRepository
import com.emm.justchill.core.database.transaction.DefaultTransactionRepository
import com.emm.justchill.core.database.transaction.DefaultTransactionSearchRepository
import com.emm.justchill.core.database.transaction.DefaultTransactionStatsRepository
import com.emm.justchill.core.database.transaction.DefaultTransactionUndoRepository
import com.emm.justchill.core.database.transaction.MonthLedgerLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionStatsLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionUndoLocalDataSource
import com.emm.justchill.core.domain.account.AccountMovementCountsRepository
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.category.CategoryUsageRepository
import com.emm.justchill.core.domain.category.MovementCountsRepository
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanPaymentUndoRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.LoanUndoRepository
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.loan.PersonLoansRepository
import com.emm.justchill.core.domain.loan.PersonPaymentRepository
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.MonthRange
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.split.SpendSplitRepository
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionSearchRepository
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Instant

private const val START: String = "2026-12-01"
private const val END: String = "2027-01-01"

@RunWith(RobolectricTestRunner::class)
class BrokenDatabaseTest {

    private val database: JustChillDatabase = JustChillDatabase(
        AndroidSqliteDriver(SchemaWithoutTables, RuntimeEnvironment.getApplication(), name = null),
    )
    private val ledger = LedgerDatabase(database, Dispatchers.Unconfined)

    private val accounts: AccountRepository = DefaultAccountRepository(AccountLocalDataSource(ledger, Clock.System))
    private val accountCounts: AccountMovementCountsRepository =
        DefaultAccountMovementCountsRepository(AccountMovementCountsLocalDataSource(ledger))
    private val categories: CategoryRepository =
        DefaultCategoryRepository(CategoryLocalDataSource(ledger, Clock.System))
    private val usages: CategoryUsageRepository =
        DefaultCategoryUsageRepository(CategoryUsageLocalDataSource(ledger))
    private val movementCounts: MovementCountsRepository =
        DefaultMovementCountsRepository(MovementCountsLocalDataSource(ledger))
    private val loans: LoanRepository = DefaultLoanRepository(LoanLocalDataSource(ledger, Clock.System))
    private val payments: LoanPaymentRepository =
        DefaultLoanPaymentRepository(LoanPaymentLocalDataSource(ledger, Clock.System))
    private val personBalances: PersonBalanceRepository =
        DefaultPersonBalanceRepository(PersonBalanceLocalDataSource(ledger))
    private val personLoans: PersonLoansRepository = DefaultPersonLoansRepository(PersonLoansLocalDataSource(ledger))
    private val transactions: TransactionRepository =
        DefaultTransactionRepository(TransactionLocalDataSource(ledger, Clock.System))
    private val searches: TransactionSearchRepository =
        DefaultTransactionSearchRepository(TransactionLocalDataSource(ledger, Clock.System))
    private val monthLedgers: MonthLedgerRepository =
        DefaultMonthLedgerRepository(MonthLedgerLocalDataSource(ledger))
    private val stats: TransactionStatsRepository =
        DefaultTransactionStatsRepository(TransactionStatsLocalDataSource(ledger))
    private val transactionUndo: TransactionUndoRepository =
        DefaultTransactionUndoRepository(TransactionUndoLocalDataSource(ledger, Clock.System))
    private val loanUndo: LoanUndoRepository =
        DefaultLoanUndoRepository(LoanUndoLocalDataSource(ledger, Clock.System))
    private val paymentUndo: LoanPaymentUndoRepository =
        DefaultLoanPaymentUndoRepository(LoanPaymentUndoLocalDataSource(ledger, Clock.System))
    private val personPayments: PersonPaymentRepository =
        DefaultPersonPaymentRepository(PersonPaymentLocalDataSource(ledger, Clock.System))
    private val splits: SpendSplitRepository =
        DefaultSpendSplitRepository(SpendSplitLocalDataSource(ledger, Clock.System))
    private val limits: MonthlyLimitRepository =
        DefaultMonthlyLimitRepository(MonthlyLimitLocalDataSource(ledger, Clock.System))
    private val snapshots: SnapshotStore = SqlDelightSnapshotStore(ledger, Clock.System)

    private val accountId: AccountId = AccountId("acc-1")
    private val categoryId: CategoryId = CategoryId("cat-1")
    private val loanId: LoanId = LoanId("loan-1")
    private val paymentId: LoanPaymentId = LoanPaymentId("payment-1")
    private val transactionId: TransactionId = TransactionId("tx-1")
    private val noon: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 27, 12, 0)
    private val december: YearMonth = YearMonth(2026, Month.DECEMBER)

    private val account: AccountUpsert = AccountUpsert(accountId, "Efectivo")
    private val category: CategoryUpsert = CategoryUpsert(categoryId, "Casa", "home", "blue", CategoryType.Spend)
    private val categoryUpdate: CategoryUpdate = CategoryUpdate("Casa", "home", "blue")
    private val loan: Loan = Loan(loanId, "Ana", "ana", Money(100L), 0, Money(100L), "", noon)
    private val payment: LoanPayment = LoanPayment(paymentId, loanId, Money(50L), PaymentMethod.Cash, noon, "")
    private val insert: TransactionInsert =
        TransactionInsert(TransactionType.Spend, Money(100L), "", null, noon, accountId)
    private val update: TransactionUpdate =
        TransactionUpdate(TransactionType.Spend, Money(100L), "", accountId, null, noon)
    private val spend: Transaction =
        Transaction(transactionId, TransactionType.Spend, Money(200L), "", noon, accountId, null)
    private val snapshot: LocalSnapshot = LocalSnapshot(
        accounts = emptyList(),
        categories = emptyList(),
        transactions = emptyList(),
        recurringMovements = null,
        loanDirections = emptySet(),
        loans = emptyList(),
        loanPayments = emptyList(),
        monthlyLimits = null,
    )

    private val reads: Map<String, suspend () -> Any?> = mapOf(
        "accounts.all" to { accounts.all().first() },
        "accounts.find" to { accounts.find(accountId) },
        "accounts.default" to { accounts.default().first() },
        "accountCounts.movementCounts" to { accountCounts.movementCounts().first() },
        "categories.all" to { categories.all().first() },
        "categories.count" to { categories.count() },
        "usages.usagesOf" to {
            usages.usagesOf(CategoryType.Spend, MonthRange(START, END), Instant.DISTANT_FUTURE).first()
        },
        "movementCounts.movementCounts" to { movementCounts.movementCounts().first() },
        "loans.balancesByPerson" to { loans.balancesByPerson().first() },
        "loans.loansWithBalance" to { loans.loansWithBalance("ana").first() },
        "loans.byId" to { loans.byId(loanId).first() },
        "personBalances.balancesInBothDirections" to { personBalances.balancesInBothDirections().first() },
        "personLoans.loansInBothDirections" to { personLoans.loansInBothDirections("ana").first() },
        "personPayments.loansWithPerson" to { personPayments.loansWithPerson("ana", LoanDirection.Lent).first() },
        "payments.byLoan" to { payments.byLoan(loanId).first() },
        "payments.byId" to { payments.byId(paymentId).first() },
        "payments.paidSoFar" to { payments.paidSoFar(loanId) },
        "transactions.allInRange" to { transactions.allInRange(START, END).first() },
        "transactions.fetchAllWithCategory" to { transactions.fetchAllWithCategory().first() },
        "transactions.fetchAllWithCategoryInRange" to { transactions.fetchAllWithCategoryInRange(START, END).first() },
        "transactions.observeTotals" to { transactions.observeTotals().first() },
        "transactions.observeCategoryUsageCounts" to { transactions.observeCategoryUsageCounts().first() },
        "transactions.countLiveByAccount" to { transactions.countLiveByAccount(accountId) },
        "transactions.find" to { transactions.find(transactionId) },
        "transactions.searchWithCategory" to { transactions.searchWithCategory(TransactionFilter()).first() },
        "searches.observe" to { searches.observe(TransactionFilter()).first() },
        "monthLedgers.observe" to { monthLedgers.observe(december).first() },
        "stats.topUsedCategoryIds" to { stats.topUsedCategoryIds(TransactionType.Spend, START, 1) },
        "stats.topUsedCombos" to { stats.topUsedCombos(TransactionType.Spend, START, 1) },
        "stats.lastUsedAccountId" to { stats.lastUsedAccountId() },
        "limits.inForceIn" to { limits.inForceIn(december).first() },
        "limits.hasEverBeenSet" to { limits.hasEverBeenSet().first() },
        "snapshots.export" to { snapshots.export() },
        "snapshots.latestLocalChangeAt" to { snapshots.latestLocalChangeAt() },
        "snapshots.observeLatestLocalChangeAt" to { snapshots.observeLatestLocalChangeAt().first() },
    )

    private val writes: Map<String, suspend () -> Any?> = mapOf(
        "accounts.create" to { accounts.create(account) },
        "accounts.update" to { accounts.update(accountId, account) },
        "accounts.delete" to { accounts.delete(accountId) },
        "categories.create" to { categories.create(category) },
        "categories.update" to { categories.update(categoryId, categoryUpdate) },
        "categories.delete" to { categories.delete(categoryId) },
        "loans.create" to { loans.create(loan) },
        "loans.update" to { loans.update(loan) },
        "loans.delete" to { loans.delete(loanId) },
        "payments.create" to { payments.create(payment) },
        "payments.update" to { payments.update(payment) },
        "payments.delete" to { payments.delete(paymentId) },
        "transactions.create" to { transactions.create(transactionId, insert) },
        "transactions.update" to { transactions.update(transactionId, update) },
        "transactions.delete" to { transactions.delete(transactionId) },
        "transactionUndo.undoSave" to { transactionUndo.undoSave(transactionId, insert) },
        "transactionUndo.deleteWithUndo" to { transactionUndo.deleteWithUndo(transactionId) },
        "loanUndo.undoSave" to { loanUndo.undoSave(loan) },
        "loanUndo.deleteWithUndo" to { loanUndo.deleteWithUndo(loanId) },
        "paymentUndo.undoSave" to { paymentUndo.undoSave(listOf(payment)) },
        "paymentUndo.deleteWithUndo" to { paymentUndo.deleteWithUndo(paymentId) },
        "personPayments.createTogether" to {
            personPayments.createTogether(listOf(payment), LoansWithPerson("ana", LoanDirection.Lent, emptyList()))
        },
        "splits.split" to { splits.split(spend, Money(100L), listOf(loan)) },
        "limits.replaceFromMonthOn" to { limits.replaceFromMonthOn(MonthlyLimit(december, Money(100L))) },
        "snapshots.restore" to { snapshots.restore(snapshot, replacing = snapshot) },
    )

    @Test
    fun `every read of a broken database is a failed read`() = runTest {
        reads.forEach { (name: String, read: suspend () -> Any?) ->
            assertFailsWith<DomainException.DatabaseReadError>(name) { read() }
        }
    }

    @Test
    fun `every write to a broken database is a failed write`() = runTest {
        writes.forEach { (name: String, write: suspend () -> Any?) ->
            assertFailsWith<DomainException.DatabaseError>(name) { write() }
        }
    }
}
