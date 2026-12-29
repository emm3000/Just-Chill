package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OpenReportTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val yape = Account(AccountId("yape"), "Yape", AccountType.Wallet)
    private val food = Category(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend)

    private val november: YearMonth = YearMonth(2026, Month.NOVEMBER)
    private val december: YearMonth = YearMonth(2026, Month.DECEMBER)
    private val january: YearMonth = YearMonth(2027, Month.JANUARY)

    private val lunch: TransactionWithCategory = spend(december, 1_800L)

    private val dates: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, Month.DECEMBER, 27))
    private val ledger = FakeLedger()
    private val limits = FakeMonthlyLimits()
    private val accounts = FakeAccounts(listOf(yape))

    @Test
    fun `a movement saved over the page counts at once`() = runTest {
        val vm: ReportViewModel = openedReport()

        ledger.movements += spend(december, 200L)
        advanceUntilIdle()

        assertEquals(Money(2_000L), vm.report().spend)
    }

    @Test
    fun `a movement edited over the page takes its new amount`() = runTest {
        val vm: ReportViewModel = openedReport()

        ledger.movements = listOf(lunch.copy(amount = Money(2_500L)))
        advanceUntilIdle()

        assertEquals(Money(2_500L), vm.report().spend)
    }

    @Test
    fun `a movement deleted over the page stops counting`() = runTest {
        ledger.movements = listOf(spend(december, 200L))
        val vm: ReportViewModel = openedReport()

        ledger.movements -= lunch
        advanceUntilIdle()

        assertEquals(Money(200L), vm.report().spend)
    }

    @Test
    fun `a movement brought back over the page counts again`() = runTest {
        val vm: ReportViewModel = openedReport()
        ledger.movements -= lunch
        advanceUntilIdle()
        assertEquals(ReportPage.EmptyLedger, vm.state.value.page)

        ledger.movements += lunch
        advanceUntilIdle()

        assertEquals(Money(1_800L), vm.report().spend)
    }

    @Test
    fun `a limit changed over the page is the one drawn`() = runTest {
        val vm: ReportViewModel = openedReport()

        limits.changes = listOf(MonthlyLimit(december, Money(180_000L)))
        advanceUntilIdle()

        assertEquals(listOf(Money(180_000L)), vm.report().lastMonths.map(MonthSpendUi::limit))
    }

    @Test
    fun `a category renamed over the page takes its new name`() = runTest {
        val vm: ReportViewModel = openedReport()

        ledger.movements = listOf(lunch.copy(category = food.copy(name = "Restaurantes")))
        advanceUntilIdle()

        assertEquals(listOf("Restaurantes"), vm.report().categories.map(CategorySpendUi::name))
    }

    @Test
    fun `an account changed over the page takes its new type`() = runTest {
        val vm: ReportViewModel = openedReport()

        accounts.accounts = listOf(yape.copy(type = AccountType.Cash))
        advanceUntilIdle()

        assertEquals(listOf<AccountType?>(AccountType.Cash), vm.report().accounts.map(AccountSpendUi::type))
    }

    @Test
    fun `asking for another month stops the read of the one before`() = runTest {
        val vm: ReportViewModel = openedReport()
        val readsOfOneMonth: Int = ledger.openReads
        assertTrue(readsOfOneMonth > 0)

        send(vm, ReportIntent.MonthSelected(november))

        assertEquals(readsOfOneMonth, ledger.openReads)
    }

    @Test
    fun `a late answer never lands on another month`() = runTest {
        val vm: ReportViewModel = openedReport()
        val months: List<YearMonth> = recordMonths(vm)
        val slow: CompletableDeferred<Unit> = CompletableDeferred()
        ledger.gate = slow
        send(vm, ReportIntent.MonthSelected(november))
        ledger.gate = CompletableDeferred(Unit)
        send(vm, ReportIntent.MonthSelected(january))

        slow.complete(Unit)
        ledger.movements += spend(november, 900L)
        advanceUntilIdle()

        assertEquals(listOf(december, january), months.distinct())
    }

    @Test
    fun `a hidden page reads nothing`() = runTest {
        val vm: ReportViewModel = openedReport()
        assertTrue(ledger.openReads > 0)

        send(vm, ReportIntent.ScreenHidden)

        assertEquals(0, ledger.openReads)
    }

    @Test
    fun `coming back shows what was saved meanwhile without a loading page`() = runTest {
        val vm: ReportViewModel = openedReport()
        send(vm, ReportIntent.ScreenHidden)
        ledger.movements += spend(december, 200L)
        val pages: List<ReportPage> = recordPages(vm)

        send(vm, ReportIntent.ScreenShown)

        assertEquals(
            listOf(Money(1_800L), Money(2_000L)),
            pages.map { page: ReportPage -> (page as ReportPage.Loaded).report.spend },
        )
    }

    @Test
    fun `coming back to figures that were up to date shows no warning while they are read`() = runTest {
        val vm: ReportViewModel = openedReport()
        send(vm, ReportIntent.ScreenHidden)
        ledger.gate = CompletableDeferred()

        send(vm, ReportIntent.ScreenShown)

        assertEquals(ReportFreshness.UpToDate, vm.freshness())
    }

    @Test
    fun `coming back after midnight compares with today`() = runTest {
        val vm: ReportViewModel = openedReport()
        send(vm, ReportIntent.ScreenHidden)
        dates.value = LocalDate(2027, Month.JANUARY, 1)

        send(vm, ReportIntent.ScreenShown)

        assertEquals(january, vm.state.value.currentMonth)
        assertEquals(MonthTiming.Closed, vm.report().timing)
    }

    @Test
    fun `a new day over the page widens what it is compared with`() = runTest {
        ledger.movements = listOf(spend(november, 100L, day = 1), spend(november, 700L, day = 28))
        val vm: ReportViewModel = openedReport()
        assertEquals(Money(1_700L), vm.report().differenceWithMonthBefore)

        dates.value = LocalDate(2026, Month.DECEMBER, 28)
        advanceUntilIdle()

        assertEquals(Money(1_000L), vm.report().differenceWithMonthBefore)
    }

    @Test
    fun `a movement saved after midnight counts in the month left open`() = runTest {
        val vm: ReportViewModel = openedReport()
        dates.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        ledger.movements += spend(december, 200L)
        advanceUntilIdle()

        assertEquals(december, vm.report().month)
        assertEquals(Money(2_000L), vm.report().spend)
    }

    @Test
    fun `a read that breaks over the page keeps its figures under the notice`() = runTest {
        val vm: ReportViewModel = openedReport()
        val before: MonthReportUi = vm.report()

        breakTheLedger()

        assertEquals(ReportPage.Loaded(before, ReportFreshness.Outdated), vm.state.value.page)
    }

    @Test
    fun `trying again after a broken read follows the ledger again`() = runTest {
        val vm: ReportViewModel = openedReport()
        breakTheLedger()
        ledger.isReadable = true
        send(vm, ReportIntent.RetryClicked)

        ledger.movements += spend(december, 200L)
        advanceUntilIdle()

        assertEquals(ReportFreshness.UpToDate, vm.freshness())
        assertEquals(Money(2_001L), vm.report().spend)
    }

    @Test
    fun `trying again leaves a read that did not stop alone`() = runTest {
        val vm: ReportViewModel = openedReport()
        val startedOnOpening: Int = ledger.startedReads

        send(vm, ReportIntent.RetryClicked)

        assertEquals(startedOnOpening, ledger.startedReads)
    }

    private fun TestScope.openedReport(): ReportViewModel {
        ledger.movements += lunch
        val vm = ReportViewModel(ledger, accounts, ledger, limits, FakeTodayFlow(dates))
        send(vm, ReportIntent.ScreenShown)
        return vm
    }

    private fun TestScope.breakTheLedger() {
        ledger.isReadable = false
        ledger.movements += spend(december, 1L)
        advanceUntilIdle()
    }

    private fun TestScope.send(vm: ReportViewModel, intent: ReportIntent) {
        vm.onIntent(intent)
        advanceUntilIdle()
    }

    private fun TestScope.recordMonths(vm: ReportViewModel): List<YearMonth> {
        val months: MutableList<YearMonth> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.collect { state: ReportUiState -> months += state.month }
        }
        return months
    }

    private fun TestScope.recordPages(vm: ReportViewModel): List<ReportPage> {
        val pages: MutableList<ReportPage> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.collect { state: ReportUiState -> pages += state.page }
        }
        return pages
    }

    private fun ReportViewModel.report(): MonthReportUi = (state.value.page as ReportPage.Loaded).report

    private fun ReportViewModel.freshness(): ReportFreshness = (state.value.page as ReportPage.Loaded).freshness

    private fun spend(month: YearMonth, cents: Long, day: Int = 10): TransactionWithCategory =
        movement(TransactionType.Spend, LocalDate(month.year, month.month, day), cents, food, yape)
}
