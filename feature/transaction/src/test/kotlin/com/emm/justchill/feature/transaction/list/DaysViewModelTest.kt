package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.transaction.TransactionUi
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.transaction.list.SeeTransactionsIntent.AmountFilterIntent
import com.emm.justchill.feature.transaction.list.SeeTransactionsIntent.LedgerViewIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val AUGUST: YearMonth = YearMonth(2026, Month.AUGUST)
private val JULY: YearMonth = YearMonth(2026, Month.JULY)
private val FOOD: Category = categoryFixture("food")
private val PAYDAY: CalendarDayKey = CalendarDayKey(LocalDate(2026, Month.AUGUST, 14))
private val LUNCH_DAY: CalendarDayKey = CalendarDayKey(LocalDate(2026, Month.AUGUST, 5))

class DaysViewModelTest {

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val ledger: MutableStateFlow<List<TransactionWithCategory>> = MutableStateFlow(
        listOf(
            transactionFixture("last day", TransactionType.Spend, 400L, AUGUST, daysIntoMonth = 31),
            transactionFixture("salary", TransactionType.Income, 5_000L, AUGUST, daysIntoMonth = 14),
            transactionFixture("lunch", TransactionType.Spend, 1_000L, AUGUST),
            transactionFixture("dinner", TransactionType.Spend, 2_000L, AUGUST, category = FOOD),
            transactionFixture("refund", TransactionType.Income, 60L, AUGUST),
            transactionFixture("first day", TransactionType.Spend, 300L, AUGUST, daysIntoMonth = 1),
            transactionFixture("july last day", TransactionType.Spend, 9_000L, JULY, daysIntoMonth = 31),
            transactionFixture("july lunch", TransactionType.Spend, 700L, JULY, category = FOOD),
        ),
    )
    private val today: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, Month.AUGUST, 31))

    @Test
    fun `nothing is laid on a calendar until the days are chosen`() = runTest(dispatcher) {
        val state: SeeTransactionsUiState = openMonth().state.value

        assertTrue(state.days.isNotEmpty())
        assertNull(state.groups)
    }

    @Test
    fun `the days add up to what the month spent`() = runTest(dispatcher) {
        val state: SeeTransactionsUiState = openDays().state.value

        assertEquals(Money(3_700L), state.summary?.spend)
        assertEquals(3_700L, state.spendOfTheDays())
    }

    @Test
    fun `the days add up to what the month earned`() = runTest(dispatcher) {
        val state: SeeTransactionsUiState = openDays().state.value

        assertEquals(Money(5_060L), state.summary?.income)
        assertEquals(5_060L, state.calendarDays().sumOf { day: CalendarDay -> day.income?.cents ?: 0L })
    }

    @Test
    fun `the categories stay drawn until the days arrive`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openDays()
        choose(vm, LedgerView.Categories)
        val shown: MutableList<LedgerView> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.collect { state: SeeTransactionsUiState ->
                if (state.view == LedgerView.Days) shown += state.shownView
            }
        }

        choose(vm, LedgerView.Days)

        assertEquals(listOf(LedgerView.Categories, LedgerView.Days), shown)
    }

    @Test
    fun `a search leaves on the days only what it finds`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openDays()

        vm.onIntent(SeeTransactionsIntent.OnQueryChanged("lunch"))
        advanceUntilIdle()

        assertEquals(1_700L, vm.state.value.spendOfTheDays())
    }

    @Test
    fun `a search draws a calendar for each month it finds`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openDays()

        vm.onIntent(SeeTransactionsIntent.OnQueryChanged("lunch"))
        advanceUntilIdle()

        assertEquals(listOf(AUGUST, JULY), vm.state.value.calendar?.map(CalendarMonth::month))
    }

    @Test
    fun `a category filter leaves on the days only its movements`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openDays()

        vm.onIntent(SeeTransactionsIntent.OnCategorySelected(FOOD.categoryId.value))
        advanceUntilIdle()

        assertEquals(2_700L, vm.state.value.spendOfTheDays())
    }

    @Test
    fun `an amount range leaves on the days only what falls in it`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openDays()

        vm.onIntent(AmountFilterIntent.OnAmountSheetRequested(AmountRangeTarget.Min))
        vm.onIntent(AmountFilterIntent.OnAmountConfirmed("700"))
        vm.onIntent(AmountFilterIntent.OnAmountSheetRequested(AmountRangeTarget.Max))
        vm.onIntent(AmountFilterIntent.OnAmountConfirmed("1000"))
        advanceUntilIdle()

        assertEquals(1_700L, vm.state.value.spendOfTheDays())
    }

    @Test
    fun `a movement at the first minute of the month is on its first day`() = runTest(dispatcher) {
        val firstDay = LocalDate(2026, Month.AUGUST, 1)

        assertEquals(listOf(firstDay), daysOfTheOnlyMovementAt(LocalDateTime(firstDay, LocalTime(0, 0))))
    }

    @Test
    fun `a movement at the last minute of the month is on its last day`() = runTest(dispatcher) {
        val lastDay = LocalDate(2026, Month.AUGUST, 31)

        assertEquals(listOf(lastDay), daysOfTheOnlyMovementAt(LocalDateTime(lastDay, LocalTime(23, 59))))
    }

    @Test
    fun `an opened day holds its own movements alone`() = runTest(dispatcher) {
        val opened: CalendarDay = assertNotNull(openLunchDay().state.value.openedDay)

        assertEquals(
            listOf("lunch", "dinner", "refund"),
            opened.movements.transactions.map(TransactionUi::transactionId),
        )
    }

    @Test
    fun `closing a day returns to the days`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openLunchDay()

        vm.onIntent(LedgerViewIntent.OnGroupClosed)

        assertNull(vm.state.value.openedDay)
        assertEquals(LedgerView.Days, vm.state.value.shownView)
    }

    @Test
    fun `another month closes the opened day`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openLunchDay()

        vm.onIntent(SeeTransactionsIntent.OnMonthSelected(JULY))
        vm.onIntent(SeeTransactionsIntent.OnMonthSelected(AUGUST))
        advanceUntilIdle()

        assertTrue(LUNCH_DAY in vm.state.value.calendarDays().map(CalendarDay::key))
        assertNull(vm.state.value.openedDay)
    }

    @Test
    fun `a day left without movements does not open again when one arrives`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openDays()
        vm.onIntent(LedgerViewIntent.OnGroupOpened(PAYDAY))
        val full: List<TransactionWithCategory> = ledger.value

        ledger.value = full.filterNot { row: TransactionWithCategory -> row.occurredAt.date == PAYDAY.date }
        advanceUntilIdle()
        ledger.value = full
        advanceUntilIdle()

        assertTrue(PAYDAY in vm.state.value.calendarDays().map(CalendarDay::key))
        assertNull(vm.state.value.openedDay)
    }

    @Test
    fun `an opened day stays open while it keeps a movement`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openLunchDay()

        ledger.value = ledger.value.filterNot { row: TransactionWithCategory -> row.transactionId.value == "dinner" }
        advanceUntilIdle()

        assertEquals(Money(1_000L), vm.state.value.openedDay?.spend)
    }

    private fun TestScope.daysOfTheOnlyMovementAt(occurredAt: LocalDateTime): List<LocalDate> {
        ledger.value = ledger.value.take(1).map { row: TransactionWithCategory -> row.copy(occurredAt = occurredAt) }
        return openDays().state.value.calendarDays().map { day: CalendarDay -> day.key.date }
    }

    private fun TestScope.openMonth(): SeeTransactionsViewModel {
        val vm = SeeTransactionsViewModel(
            categoryRepository = FakeCategoryRepository(FOOD),
            transactionRepository = FakeTransactionRepository(ledger),
            todayFlow = FakeTodayFlow(today),
            getLedgerGroups = GetLedgerGroups(grouping = dispatcher),
        )
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.openDays(): SeeTransactionsViewModel {
        val vm: SeeTransactionsViewModel = openMonth()
        choose(vm, LedgerView.Days)
        return vm
    }

    private fun TestScope.openLunchDay(): SeeTransactionsViewModel {
        val vm: SeeTransactionsViewModel = openDays()
        vm.onIntent(LedgerViewIntent.OnGroupOpened(LUNCH_DAY))
        return vm
    }

    private fun TestScope.choose(vm: SeeTransactionsViewModel, view: LedgerView) {
        vm.onIntent(LedgerViewIntent.OnViewSelected(view))
        advanceUntilIdle()
    }

    private fun SeeTransactionsUiState.calendarDays(): List<CalendarDay> =
        calendar.orEmpty().flatMap { month: CalendarMonth -> month.days.values }

    private fun SeeTransactionsUiState.spendOfTheDays(): Long =
        calendarDays().sumOf { day: CalendarDay -> day.spend?.cents ?: 0L }
}
