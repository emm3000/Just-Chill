package com.emm.justchill.feature.report

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.backup.replaceAllWith
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.account.AccountLocalDataSource
import com.emm.justchill.core.database.account.DefaultAccountRepository
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.database.limit.DefaultMonthlyLimitRepository
import com.emm.justchill.core.database.limit.MonthlyLimitLocalDataSource
import com.emm.justchill.core.database.transaction.DefaultMonthLedgerRepository
import com.emm.justchill.core.database.transaction.DefaultTransactionRepository
import com.emm.justchill.core.database.transaction.MonthLedgerLocalDataSource
import com.emm.justchill.core.database.transaction.TransactionLocalDataSource
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.inMemorySqliteDriver
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

private const val MOVEMENTS: Int = 20_000
private const val MONTHS_ON_THE_PAGE: Int = 6

class ReportReadCostTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val yape = Account(AccountId("yape"), "Yape")
    private val december: YearMonth = YearMonth(2026, Month.DECEMBER)
    private val lunch = TransactionInsert(
        type = TransactionType.Spend,
        amount = Money(1_800L),
        description = "Menú",
        categoryId = null,
        occurredAt = LocalDateTime(2026, Month.DECEMBER, 27, 13, 0),
        accountId = yape.accountId,
    )

    private val phoneClock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }

    private val driver: SqlDriver = inMemorySqliteDriver()
    private val reportDriver = QueryCountingDriver(driver)
    private val writes = LedgerDatabase(JustChillDatabase(driver), Dispatchers.Unconfined)
    private val reads = LedgerDatabase(JustChillDatabase(reportDriver), Dispatchers.Unconfined)

    private val savedMovements = DefaultTransactionRepository(TransactionLocalDataSource(writes, phoneClock))
    private val savedLimits = DefaultMonthlyLimitRepository(MonthlyLimitLocalDataSource(writes, phoneClock))
    private val backups: SnapshotStore = SqlDelightSnapshotStore(writes, phoneClock)

    @Before
    fun createTheLedger() {
        JustChillDatabase.Schema.create(driver)
    }

    @After
    fun closeTheLedger() {
        driver.close()
    }

    @Test
    fun `a movement saved over a page of twenty thousand is one query`() = runTest {
        backups.replaceAllWith(ledgerOf(movementsInEachOfTheLast(months = 60)))
        val vm: ReportViewModel = openedReport()
        val before: Money = vm.report().spend

        assertEquals(1, queriesOf { savedMovements.create(TransactionId("lunch"), lunch) })
        assertEquals(before + lunch.amount, vm.report().spend)
    }

    @Test
    fun `a page whose first month is idle asks once more for what came before`() = runTest {
        backups.replaceAllWith(ledgerOf(movementsOf(YearMonth(2020, Month.MARCH))))
        val vm: ReportViewModel = openedReport()

        assertEquals(2, queriesOf { savedMovements.create(TransactionId("lunch"), lunch) })
        assertEquals(lunch.amount, vm.report().spend)
    }

    @Test
    fun `a limit changed over the page is one query for each month drawn`() = runTest {
        backups.replaceAllWith(ledgerOf(movementsInEachOfTheLast(months = 60)))
        val vm: ReportViewModel = openedReport()

        assertEquals(
            MONTHS_ON_THE_PAGE,
            queriesOf { savedLimits.replaceFromMonthOn(MonthlyLimit(december, Money(180_000L))) },
        )
        assertEquals(Money(180_000L), vm.report().lastMonths.last().limit)
    }

    @Test
    fun `a restore of twenty thousand movements reads the page once`() = runTest {
        savedMovements.create(TransactionId("lunch"), lunch)
        val vm: ReportViewModel = openedReport()
        val restored: List<Transaction> = movementsInEachOfTheLast(months = 60)
        val oneForMovementsAndOneForAccounts: Int = 2

        assertEquals(
            oneForMovementsAndOneForAccounts + MONTHS_ON_THE_PAGE,
            queriesOf { backups.replaceAllWith(ledgerOf(restored)) },
        )
        assertEquals(
            restored.filter { YearMonth.of(it.occurredAt.date) == december }.sumOf { it.amount.cents },
            vm.report().spend.cents,
        )
    }

    @Test
    fun `a hidden page asks for nothing when a movement is saved`() = runTest {
        backups.replaceAllWith(ledgerOf(movementsInEachOfTheLast(months = 60)))
        val vm: ReportViewModel = openedReport()
        vm.onIntent(ReportIntent.ScreenHidden)

        assertEquals(0, queriesOf { savedMovements.create(TransactionId("lunch"), lunch) })
    }

    private suspend fun TestScope.queriesOf(write: suspend () -> Unit): Int {
        val before: Int = reportDriver.queries
        write()
        advanceUntilIdle()
        return reportDriver.queries - before
    }

    private fun TestScope.openedReport(): ReportViewModel {
        val vm = ReportViewModel(
            transactionRepository = DefaultTransactionRepository(TransactionLocalDataSource(reads, phoneClock)),
            accountRepository = DefaultAccountRepository(AccountLocalDataSource(reads, phoneClock)),
            monthLedgerRepository = DefaultMonthLedgerRepository(MonthLedgerLocalDataSource(reads)),
            monthlyLimitRepository = DefaultMonthlyLimitRepository(MonthlyLimitLocalDataSource(reads, phoneClock)),
            todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.DECEMBER, 28))),
        )
        vm.onIntent(ReportIntent.ScreenShown)
        advanceUntilIdle()
        return vm
    }

    private fun ReportViewModel.report(): MonthReportUi = (state.value.page as ReportPage.Loaded).report

    private fun ledgerOf(movements: List<Transaction>): LocalSnapshot = LocalSnapshot(
        accounts = listOf(yape),
        categories = emptyList(),
        transactions = movements,
        recurringMovements = null,
        loanDirections = emptySet(),
        loans = emptyList(),
        loanPayments = emptyList(),
        monthlyLimits = listOf(MonthlyLimit(december, Money(150_000L))),
    )

    private fun movementsInEachOfTheLast(months: Int): List<Transaction> {
        val spread: List<YearMonth> = YearMonth.windowEndingAt(december, months)
        return List(MOVEMENTS) { index: Int -> movement(index, spread[index % months]) }
    }

    private fun movementsOf(month: YearMonth): List<Transaction> =
        List(MOVEMENTS) { index: Int -> movement(index, month) }

    private fun movement(index: Int, month: YearMonth): Transaction = Transaction(
        transactionId = TransactionId("movement-$index"),
        type = TransactionType.Spend,
        amount = Money(100L + index),
        description = "",
        occurredAt = LocalDateTime(month.year, month.month, 1 + index % 27, 13, 0),
        accountId = yape.accountId,
        categoryId = null,
    )
}
