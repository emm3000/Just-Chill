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
import kotlinx.coroutines.flow.first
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReportViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val yape = Account(AccountId("yape"), "Yape", AccountType.Wallet)
    private val cash = Account(AccountId("cash"), "Efectivo", AccountType.Cash)
    private val food = Category(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend)
    private val transport = Category(CategoryId("car"), "Transporte", "car", "blue", CategoryType.Spend)

    private val october: YearMonth = YearMonth(2026, Month.OCTOBER)
    private val may: YearMonth = YearMonth(2026, Month.MAY)
    private val january: YearMonth = YearMonth(2027, Month.JANUARY)

    private val dates: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, Month.DECEMBER, 27))
    private val ledger = FakeLedger()
    private val limits = FakeMonthlyLimits()

    @Test
    fun `the figure of the month is everything spent in it`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L), spend(december, 2_000L), spend(november, 900L))

        assertEquals(Money(3_800L), shownReport().spend)
    }

    @Test
    fun `income is what came in during the month`() = runTest {
        ledger.movements = listOf(income(december, 320_000L), income(november, 100L), spend(december, 1_800L))

        assertEquals(Money(320_000L), shownReport().income)
    }

    @Test
    fun `the difference stops at the same day of the month before`() = runTest {
        ledger.movements = listOf(
            spend(december, 1_000L, day = 27),
            spend(november, 700L, day = 27),
            spend(november, 5_000L, day = 28),
        )

        assertEquals(Money(300L), shownReport().differenceWithMonthBefore)
    }

    @Test
    fun `the first month of the ledger is compared with nothing`() = runTest {
        ledger.movements = listOf(spend(december, 1_000L))

        assertNull(shownReport().differenceWithMonthBefore)
    }

    @Test
    fun `a month still to come is compared with nothing`() = runTest {
        ledger.movements = listOf(spend(december, 1_000L), spend(january, 500L))

        assertNull(shownReport(january).differenceWithMonthBefore)
    }

    @Test
    fun `the shares add up to the figure of the month`() = runTest {
        ledger.movements = listOf(
            spend(december, 1_001L, category = food),
            spend(december, 999L, category = transport),
            spend(december, 1_000L, category = null),
            spend(december, 1L, category = food),
            income(december, 5_000L),
        )

        val report: MonthReportUi = shownReport()

        assertEquals(report.spend.cents, report.categories.sumOf { it.spend.cents })
        assertEquals(100, report.categories.sumOf(CategorySpendUi::wholePercent))
        assertEquals(report.spend.cents, report.accounts.sumOf { it.spend.cents })
    }

    @Test
    fun `categories go from the one that took the most to the least`() = runTest {
        ledger.movements = listOf(
            spend(december, 100L, category = null),
            spend(december, 200L, category = transport),
            spend(december, 300L, category = food),
        )

        assertEquals(
            listOf("Comida", "Transporte", "Sin categoría"),
            shownReport().categories.map(CategorySpendUi::name),
        )
    }

    @Test
    fun `an account counts its spends alone`() = runTest {
        ledger.movements = listOf(
            spend(december, 100L, account = yape),
            spend(december, 200L, account = yape),
            income(december, 5_000L, account = yape),
            spend(december, 50L, account = cash),
        )

        assertEquals(
            listOf(
                AccountSpendUi("Yape", AccountType.Wallet, spend = Money(300L), spendCount = 2),
                AccountSpendUi("Efectivo", AccountType.Cash, spend = Money(50L), spendCount = 1),
            ),
            shownReport().accounts,
        )
    }

    @Test
    fun `the six months end in the month shown`() = runTest {
        ledger.movements = listOf(spend(may, 100L), spend(october, 300L), spend(december, 500L))

        val shown: List<MonthSpendUi> = shownReport(october).lastMonths

        assertEquals(YearMonth.windowEndingAt(october, 6), shown.map(MonthSpendUi::month))
        assertEquals(listOf(100L, 0L, 0L, 0L, 0L, 300L), shown.map { it.spend.cents })
    }

    @Test
    fun `months before the first movement are left out`() = runTest {
        ledger.movements = listOf(income(october, 100L), spend(december, 500L))

        assertEquals(listOf(october, november, december), shownReport().lastMonths.map(MonthSpendUi::month))
    }

    @Test
    fun `idle months after an older movement are kept`() = runTest {
        ledger.movements = listOf(spend(may, 100L), spend(december, 500L))

        assertEquals(6, shownReport().lastMonths.size)
    }

    @Test
    fun `each month keeps the limit it had`() = runTest {
        ledger.movements = listOf(spend(october, 300L), spend(december, 500L))
        limits.changes = listOf(MonthlyLimit(may, Money(150_000L)), MonthlyLimit(december, Money(180_000L)))

        assertEquals(
            listOf(Money(150_000L), Money(150_000L), Money(180_000L)),
            shownReport().lastMonths.map(MonthSpendUi::limit),
        )
    }

    @Test
    fun `a month before the first limit has none`() = runTest {
        ledger.movements = listOf(spend(october, 300L), spend(december, 500L))
        limits.changes = listOf(MonthlyLimit(november, Money(180_000L)))

        assertEquals(
            listOf(null, Money(180_000L), Money(180_000L)),
            shownReport().lastMonths.map(MonthSpendUi::limit),
        )
    }

    @Test
    fun `the month that took the limit away has none`() = runTest {
        ledger.movements = listOf(spend(october, 300L), spend(december, 500L))
        limits.changes = listOf(MonthlyLimit(may, Money(180_000L)), MonthlyLimit(december, amount = null))

        assertEquals(
            listOf(Money(180_000L), Money(180_000L), null),
            shownReport().lastMonths.map(MonthSpendUi::limit),
        )
    }

    @Test
    fun `limits that could not be read are a failure`() = runTest {
        ledger.movements = listOf(spend(december, 500L))
        limits.isReadable = false

        assertEquals(ReportPage.Unreadable, shownPage())
    }

    @Test
    fun `a ledger with no movement has nothing to sum up`() = runTest {
        assertEquals(ReportPage.EmptyLedger, shownPage())
    }

    @Test
    fun `a month with nothing noted keeps its page while the ledger has movements`() = runTest {
        ledger.movements = listOf(spend(november, 900L))

        val report: MonthReportUi = shownReport()

        assertFalse(report.hasMovements)
        assertEquals(Money(-900L), report.differenceWithMonthBefore)
    }

    @Test
    fun `months of nothing after an old movement are not an empty ledger`() = runTest {
        ledger.movements = listOf(spend(may, 100L))

        assertFalse(shownReport().hasMovements)
    }

    @Test
    fun `a month that could not be read shows the failure`() = runTest {
        ledger.isReadable = false

        assertEquals(ReportPage.Unreadable, shownPage())
    }

    @Test
    fun `trying again reads the month that failed`() = runTest {
        ledger.movements = listOf(spend(november, 900L))
        ledger.isReadable = false
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)
        send(vm, ReportIntent.MonthSelected(november))
        assertEquals(ReportPage.Unreadable, vm.state.value.page)

        ledger.isReadable = true
        send(vm, ReportIntent.RetryClicked)

        assertEquals(november, vm.report().month)
        assertEquals(Money(900L), vm.report().spend)
    }

    @Test
    fun `a failure leaves the screen while another month is read`() = runTest {
        ledger.isReadable = false
        val vm: ReportViewModel = viewModel()
        val pages: List<ReportPage> = record(vm)
        send(vm, ReportIntent.ScreenShown)
        send(vm, ReportIntent.MonthSelected(november))

        assertEquals(
            listOf(ReportPage.Loading, ReportPage.Unreadable, ReportPage.Loading, ReportPage.Unreadable),
            pages.distinctUntilChanged(),
        )
    }

    @Test
    fun `a retry goes from the failure to loading and to the figures`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L))
        ledger.isReadable = false
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)
        val pages: List<ReportPage> = record(vm)

        ledger.isReadable = true
        send(vm, ReportIntent.RetryClicked)

        assertEquals(listOf(ReportPage.Unreadable, ReportPage.Loading, ReportPage.Loaded(vm.report())), pages)
        assertEquals(Money(1_800L), vm.report().spend)
    }

    @Test
    fun `a retry that fails too goes back to the failure`() = runTest {
        ledger.isReadable = false
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)
        val pages: List<ReportPage> = record(vm)

        send(vm, ReportIntent.RetryClicked)

        assertEquals(listOf<ReportPage>(ReportPage.Unreadable, ReportPage.Loading, ReportPage.Unreadable), pages)
    }

    @Test
    fun `an old month and its notice stay in sight until the retry answers`() = runTest {
        val vm: ReportViewModel = viewModelWithOutdatedDecember()
        val before: MonthReportUi = vm.report()
        val pages: List<ReportPage> = record(vm)

        ledger.movements += spend(december, 200L)
        ledger.isReadable = true
        send(vm, ReportIntent.RetryClicked)

        assertEquals(
            listOf(ReportPage.Loaded(before, hasFailedRead = true), ReportPage.Loaded(vm.report())),
            pages,
        )
        assertEquals(Money(2_000L), vm.report().spend)
    }

    @Test
    fun `a month with nothing noted keeps its page under the notice when it is not read again`() = runTest {
        ledger.movements = listOf(spend(november, 900L))
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)
        val before: MonthReportUi = vm.report()
        assertFalse(before.hasMovements)

        ledger.isReadable = false
        comeBackTo(vm)

        assertEquals(ReportPage.Loaded(before, hasFailedRead = true), vm.state.value.page)
    }

    @Test
    fun `outdated figures keep their notice while another month is read`() = runTest {
        val vm: ReportViewModel = viewModelWithOutdatedDecember()
        ledger.gate = CompletableDeferred()
        send(vm, ReportIntent.RetryClicked)

        send(vm, ReportIntent.MonthSelected(november))

        assertTrue((vm.state.value.page as ReportPage.Loaded).hasFailedRead)
    }

    @Test
    fun `after a failure the title is that of the month being read`() = runTest {
        ledger.isReadable = false
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)
        ledger.gate = CompletableDeferred()

        send(vm, ReportIntent.MonthSelected(november))

        assertEquals(ReportUiState(november, december, ReportPage.Loading), vm.state.value)
    }

    @Test
    fun `a month that turns while its read fails is shown as closed`() = runTest {
        ledger.movements = listOf(
            spend(november, 1_000L, day = 5),
            spend(november, 9_000L, day = 30),
            spend(december, 1_800L),
        )
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)
        assertEquals(Money(800L), vm.report().differenceWithMonthBefore)

        ledger.isReadable = false
        dates.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(MonthTiming.Closed, vm.report().timing)
        assertEquals(Money(-8_200L), vm.report().differenceWithMonthBefore)
    }

    @Test
    fun `a closed month is compared with every day of a longer month before`() = runTest {
        ledger.movements = listOf(
            spend(october, 20_000L, day = 5),
            spend(october, 120_000L, day = 31),
            spend(november, 50_000L),
        )

        assertEquals("S/\u00A0900.00 menos que en octubre", shownReport(november).differenceText)
    }

    @Test
    fun `a ledger that began later than this day a month ago is compared with nothing`() = runTest {
        ledger.movements = listOf(spend(november, 700L, day = 28), spend(december, 1_000L))

        assertNull(shownReport().differenceWithMonthBefore)
    }

    @Test
    fun `a ledger that began on this day a month ago is compared`() = runTest {
        ledger.movements = listOf(income(november, 700L, day = 27), spend(december, 1_000L))

        assertEquals(Money(1_000L), shownReport().differenceWithMonthBefore)
    }

    @Test
    fun `an older ledger is compared with a month of late spends`() = runTest {
        ledger.movements = listOf(spend(may, 100L), spend(november, 700L, day = 28), spend(december, 1_000L))

        assertEquals(Money(1_000L), shownReport().differenceWithMonthBefore)
    }

    @Test
    fun `a read that fails over the same month keeps its figures`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L))
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)
        val before: MonthReportUi = vm.report()

        ledger.isReadable = false
        comeBackTo(vm)

        assertEquals(ReportPage.Loaded(before, hasFailedRead = true), vm.state.value.page)
    }

    @Test
    fun `a read that works again takes the warning away`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L))
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)
        ledger.isReadable = false
        comeBackTo(vm)
        ledger.isReadable = true
        send(vm, ReportIntent.RetryClicked)

        assertFalse((vm.state.value.page as ReportPage.Loaded).hasFailedRead)
    }

    @Test
    fun `a month that fails never shows the figures of the one before it`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L))
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)

        ledger.isReadable = false
        send(vm, ReportIntent.MonthSelected(november))

        assertEquals(november, vm.state.value.month)
        assertEquals(ReportPage.Unreadable, vm.state.value.page)
    }

    @Test
    fun `an empty ledger that could not be read again is a failure`() = runTest {
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)

        ledger.isReadable = false
        comeBackTo(vm)

        assertEquals(ReportPage.Unreadable, vm.state.value.page)
    }

    @Test
    fun `a ledger whose first day could not be read is never called empty`() = runTest {
        ledger.isFirstDayReadable = false

        assertEquals(ReportPage.Unreadable, shownPage())
    }

    @Test
    fun `the month asked for last wins over a slower one`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L), spend(november, 900L), spend(october, 300L))
        val vm: ReportViewModel = viewModel()
        val slow: CompletableDeferred<Unit> = CompletableDeferred()
        ledger.gate = slow
        send(vm, ReportIntent.MonthSelected(november))
        ledger.gate = CompletableDeferred(Unit)
        send(vm, ReportIntent.MonthSelected(october))

        slow.complete(Unit)
        advanceUntilIdle()

        assertEquals(october, vm.report().month)
    }

    @Test
    fun `showing the screen again counts what was saved meanwhile`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L))
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)

        ledger.movements += spend(december, 200L)
        comeBackTo(vm)

        assertEquals(Money(2_000L), vm.report().spend)
    }

    @Test
    fun `midnight closes the month without leaving it`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L))
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)

        dates.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(december, vm.report().month)
        assertEquals(MonthTiming.Closed, vm.report().timing)
        assertEquals(january, vm.state.value.currentMonth)
    }

    @Test
    fun `sharing sends the text of the page`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L))
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)

        send(vm, ReportIntent.ShareClicked)

        assertEquals(ReportEffect.ShareReport(reportShareText(vm.report())), vm.effect.first())
    }

    @Test
    fun `the month sheet closes on dismiss`() = runTest {
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.MonthTitleClicked)
        assertTrue(vm.state.value.isMonthSheetOpen)

        send(vm, ReportIntent.MonthSheetDismissed)

        assertFalse(vm.state.value.isMonthSheetOpen)
    }

    @Test
    fun `the sheet offers the months since the first movement`() = runTest {
        ledger.movements = listOf(spend(october, 300L), spend(december, 500L))
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)

        send(vm, ReportIntent.MonthTitleClicked)

        assertEquals(listOf(october, november, december), vm.state.value.pickableMonths)
    }

    @Test
    fun `the sheet of a ledger with no movement offers this month`() = runTest {
        val vm: ReportViewModel = viewModel()

        send(vm, ReportIntent.MonthTitleClicked)

        assertEquals(listOf(december), vm.state.value.pickableMonths)
    }

    @Test
    fun `the sheet still offers the month shown when the first one could not be read`() = runTest {
        ledger.isReadable = false
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.MonthSelected(november))

        send(vm, ReportIntent.MonthTitleClicked)

        assertEquals(listOf(november, december), vm.state.value.pickableMonths)
    }

    private fun viewModel(): ReportViewModel =
        ReportViewModel(ledger, FakeAccounts(listOf(yape, cash)), ledger, limits, FakeTodayFlow(dates))

    private fun TestScope.viewModelWithOutdatedDecember(): ReportViewModel {
        ledger.movements = listOf(spend(december, 1_800L))
        val vm: ReportViewModel = viewModel()
        send(vm, ReportIntent.ScreenShown)
        ledger.isReadable = false
        comeBackTo(vm)
        return vm
    }

    private fun TestScope.shownPage(month: YearMonth = december): ReportPage {
        val vm: ReportViewModel = viewModel()
        vm.onIntent(ReportIntent.MonthSelected(month))
        advanceUntilIdle()
        return vm.state.value.page
    }

    private fun TestScope.shownReport(month: YearMonth = december): MonthReportUi =
        (shownPage(month) as ReportPage.Loaded).report

    private fun TestScope.comeBackTo(vm: ReportViewModel) {
        send(vm, ReportIntent.ScreenHidden)
        send(vm, ReportIntent.ScreenShown)
    }

    private fun TestScope.send(vm: ReportViewModel, intent: ReportIntent) {
        vm.onIntent(intent)
        advanceUntilIdle()
    }

    private fun ReportViewModel.report(): MonthReportUi = (state.value.page as ReportPage.Loaded).report

    private fun TestScope.record(vm: ReportViewModel): List<ReportPage> {
        val pages: MutableList<ReportPage> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.collect { state: ReportUiState -> pages += state.page }
        }
        return pages
    }

    private fun List<ReportPage>.distinctUntilChanged(): List<ReportPage> =
        filterIndexed { index: Int, page: ReportPage -> index == 0 || page != this[index - 1] }

    private fun spend(
        month: YearMonth,
        cents: Long,
        day: Int = 10,
        category: Category? = food,
        account: Account = yape,
    ): TransactionWithCategory = movement(
        TransactionType.Spend,
        LocalDate(month.year, month.month, day),
        cents,
        category,
        account,
    )

    private fun income(
        month: YearMonth,
        cents: Long,
        day: Int = 10,
        account: Account = yape,
    ): TransactionWithCategory = movement(
        TransactionType.Income,
        LocalDate(month.year, month.month, day),
        cents,
        category = null,
        account = account,
    )
}
