package com.emm.justchill.feature.report.categoryreport

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.report.CategoryReportRoute
import com.emm.justchill.feature.report.FakeCategories
import com.emm.justchill.feature.report.FakeLedger
import com.emm.justchill.feature.report.MonthSpendUi
import com.emm.justchill.feature.report.MonthTiming
import com.emm.justchill.feature.report.movement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.number
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CategoryReportViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val yape = Account(AccountId("yape"), "Yape", AccountType.Wallet)
    private val food = Category(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend)
    private val transport = Category(CategoryId("car"), "Transporte", "car", "blue", CategoryType.Spend)

    private val may: YearMonth = YearMonth(2026, Month.MAY)
    private val september: YearMonth = YearMonth(2026, Month.SEPTEMBER)
    private val october: YearMonth = YearMonth(2026, Month.OCTOBER)
    private val november: YearMonth = YearMonth(2026, Month.NOVEMBER)
    private val december: YearMonth = YearMonth(2026, Month.DECEMBER)

    private val dates: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, Month.DECEMBER, 27))
    private val ledger = FakeLedger()
    private val categories = FakeCategories(listOf(food, transport))

    @Test
    fun `the figure is what was spent in the category during the month`() = runTest {
        ledger.movements = listOf(
            spend(december, 1_800L),
            spend(december, 2_000L),
            spend(december, 700L, category = transport),
            spend(november, 900L),
        )

        assertEquals(Money(3_800L), openedReport().spend)
    }

    @Test
    fun `the share is the one its row has in the month`() = runTest {
        ledger.movements = listOf(
            spend(december, 100L, category = food),
            spend(december, 101L, category = transport),
            spend(december, 102L, category = null),
        )

        assertEquals(33, openedReport().wholePercentOfMonth)
        assertEquals(34, openedReport(category = null).wholePercentOfMonth)
    }

    @Test
    fun `the difference stops at the same day of the month before`() = runTest {
        ledger.movements = listOf(
            spend(december, 1_000L, day = 27),
            spend(november, 700L, day = 27),
            spend(november, 5_000L, day = 28),
            spend(november, 100L, day = 1, category = transport),
        )

        assertEquals(Money(300L), openedReport().differenceWithMonthBefore)
    }

    @Test
    fun `a closed month is compared with the whole month before`() = runTest {
        ledger.movements = listOf(spend(october, 9_000L, day = 31), spend(november, 1_000L))

        assertEquals(Money(-8_000L), openedReport(month = november).differenceWithMonthBefore)
    }

    @Test
    fun `a category new this month is compared with nothing spent in it`() = runTest {
        ledger.movements = listOf(spend(december, 1_000L), spend(november, 700L, category = transport))

        assertEquals(Money(1_000L), openedReport().differenceWithMonthBefore)
    }

    @Test
    fun `the first month of the ledger is compared with nothing`() = runTest {
        ledger.movements = listOf(spend(december, 1_000L))

        assertNull(openedReport().differenceWithMonthBefore)
    }

    @Test
    fun `a month without the category stands between the others at zero`() = runTest {
        ledger.movements = listOf(
            spend(september, 500L, category = transport),
            spend(october, 300L),
            spend(december, 800L),
        )

        assertEquals(
            listOf(
                MonthSpendUi(september, Money.Zero),
                MonthSpendUi(october, Money(300L)),
                MonthSpendUi(november, Money.Zero),
                MonthSpendUi(december, Money(800L)),
            ),
            openedReport().lastMonths,
        )
    }

    @Test
    fun `the six months end in the month it was opened from`() = runTest {
        ledger.movements = listOf(spend(may, 100L), spend(october, 300L), spend(december, 500L))

        assertEquals(
            YearMonth.windowEndingAt(october, 6),
            openedReport(month = october).lastMonths.map(MonthSpendUi::month),
        )
    }

    @Test
    fun `its movements are the ones the figure adds up`() = runTest {
        val lunch: TransactionWithCategory = spend(december, 1_800L, day = 26).copy(description = "Almuerzo")
        ledger.movements = listOf(
            lunch,
            spend(december, 700L, category = transport),
            spend(november, 900L),
            movement(TransactionType.Income, LocalDate(2026, Month.DECEMBER, 3), 5_000L, food, yape),
        )

        assertEquals(
            listOf(
                CategoryMovementUi(
                    transactionId = lunch.transactionId.value,
                    note = "Almuerzo",
                    date = LocalDate(2026, Month.DECEMBER, 26),
                    accountName = "Yape",
                    amount = Money(1_800L),
                ),
            ),
            openedReport().movements,
        )
    }

    @Test
    fun `a category with nothing in the month shown keeps its page`() = runTest {
        ledger.movements = listOf(spend(november, 900L), spend(december, 700L, category = transport))

        val report: CategoryReportUi = openedReport()

        assertEquals(Money.Zero, report.spend)
        assertNull(report.wholePercentOfMonth)
        assertEquals(emptyList(), report.movements)
    }

    @Test
    fun `what has no category has a page of its own`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L), spend(december, 400L, category = null))

        val report: CategoryReportUi = openedReport(category = null)

        assertEquals("Sin categoría", report.name)
        assertEquals(Money(400L), report.spend)
    }

    @Test
    fun `a category deleted while its page is open says so`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L))
        val vm: CategoryReportViewModel = openedViewModel()
        assertEquals(Money(1_800L), vm.report().spend)

        categories.categories = listOf(transport)
        advanceUntilIdle()

        assertEquals(CategoryReportPage.DeletedCategory, vm.state.value.page)
        assertEquals("Comida", vm.state.value.title)
    }

    @Test
    fun `a category renamed while its page is open takes its new name`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L))
        val vm: CategoryReportViewModel = openedViewModel()
        assertEquals("Comida", vm.state.value.title)

        categories.categories = listOf(food.copy(name = "Restaurantes"), transport)
        advanceUntilIdle()

        assertEquals("Restaurantes", vm.state.value.title)
    }

    @Test
    fun `what changes in the ledger changes the open page`() = runTest {
        val lunch: TransactionWithCategory = spend(december, 1_800L)
        ledger.movements = listOf(lunch, spend(december, 200L))
        val vm: CategoryReportViewModel = openedViewModel()

        ledger.movements -= lunch
        advanceUntilIdle()
        assertEquals(Money(200L), vm.report().spend)

        ledger.movements += lunch
        advanceUntilIdle()
        assertEquals(Money(2_000L), vm.report().spend)
    }

    @Test
    fun `midnight closes the month without leaving it`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L))
        val vm: CategoryReportViewModel = openedViewModel()
        assertEquals(MonthTiming.Current, vm.report().timing)

        dates.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(december, vm.report().month)
        assertEquals(MonthTiming.Closed, vm.report().timing)
    }

    @Test
    fun `a category that could not be read shows the failure`() = runTest {
        ledger.isReadable = false

        assertEquals(CategoryReportPage.Unreadable, openedViewModel().state.value.page)
    }

    @Test
    fun `a retry goes from the failure to loading and to the figures`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L))
        ledger.isReadable = false
        val vm: CategoryReportViewModel = openedViewModel()
        val pages: List<CategoryReportPage> = record(vm)

        ledger.isReadable = true
        vm.onIntent(CategoryReportIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(
            listOf(CategoryReportPage.Unreadable, CategoryReportPage.Loading, CategoryReportPage.Loaded(vm.report())),
            pages,
        )
        assertEquals(Money(1_800L), vm.report().spend)
    }

    @Test
    fun `a read that fails over the page keeps its figures`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L))
        val vm: CategoryReportViewModel = openedViewModel()
        val before: CategoryReportUi = vm.report()

        breakTheLedger()

        assertEquals(CategoryReportPage.Loaded(before, hasFailedRead = true), vm.state.value.page)
    }

    @Test
    fun `old figures and their notice stay in sight until the retry answers`() = runTest {
        ledger.movements = listOf(spend(december, 1_800L))
        val vm: CategoryReportViewModel = openedViewModel()
        val before: CategoryReportUi = vm.report()
        breakTheLedger()
        val pages: List<CategoryReportPage> = record(vm)

        ledger.isReadable = true
        vm.onIntent(CategoryReportIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(
            listOf(CategoryReportPage.Loaded(before, hasFailedRead = true), CategoryReportPage.Loaded(vm.report())),
            pages,
        )
        assertEquals(Money(1_801L), vm.report().spend)
    }

    @Test
    fun `showing the page again reads what had failed`() = runTest {
        ledger.isReadable = false
        val vm: CategoryReportViewModel = openedViewModel()
        ledger.isReadable = true
        ledger.movements = listOf(spend(december, 1_800L))

        vm.onIntent(CategoryReportIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(Money(1_800L), vm.report().spend)
    }

    @Test
    fun `a month that turns while its read fails is compared whole`() = runTest {
        ledger.movements = listOf(
            spend(november, 1_000L, day = 5),
            spend(november, 9_000L, day = 30),
            spend(december, 1_800L),
        )
        val vm: CategoryReportViewModel = openedViewModel()
        assertEquals(Money(800L), vm.report().differenceWithMonthBefore)

        ledger.isReadable = false
        dates.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(MonthTiming.Closed, vm.report().timing)
        assertEquals(Money(-8_200L), vm.report().differenceWithMonthBefore)
    }

    private fun TestScope.record(vm: CategoryReportViewModel): List<CategoryReportPage> {
        val pages: MutableList<CategoryReportPage> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.collect { state: CategoryReportUiState -> pages += state.page }
        }
        return pages
    }

    private fun TestScope.breakTheLedger() {
        ledger.isReadable = false
        ledger.movements += spend(december, 1L)
        advanceUntilIdle()
    }

    private fun TestScope.openedViewModel(
        month: YearMonth = december,
        category: Category? = food,
    ): CategoryReportViewModel {
        val route = CategoryReportRoute(
            categoryId = category?.categoryId?.value,
            categoryName = category?.name ?: "Sin categoría",
            year = month.year,
            monthNumber = month.month.number,
        )
        val vm = CategoryReportViewModel(route, ledger, categories, FakeTodayFlow(dates))
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.openedReport(month: YearMonth = december, category: Category? = food): CategoryReportUi =
        openedViewModel(month, category).report()

    private fun CategoryReportViewModel.report(): CategoryReportUi =
        (state.value.page as CategoryReportPage.Loaded).report

    private fun spend(
        month: YearMonth,
        cents: Long,
        day: Int = 10,
        category: Category? = food,
    ): TransactionWithCategory =
        movement(TransactionType.Spend, LocalDate(month.year, month.month, day), cents, category, yape)
}
