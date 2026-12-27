package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.SEARCH_RESULT_LIMIT
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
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
import kotlinx.datetime.Month
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val AUGUST: YearMonth = YearMonth(2026, Month.AUGUST)
private val JULY: YearMonth = YearMonth(2026, Month.JULY)
private val FOOD: Category = categoryFixture("food", name = "Comida")
private val FOOD_INCOME: Category = categoryFixture("food-income", name = "Comida", type = CategoryType.Income)
private val FOOD_KEY: CategoryGroupKey = CategoryGroupKey(TransactionType.Spend, FOOD.categoryId)

class LedgerViewTest {

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val ledger: MutableStateFlow<List<TransactionWithCategory>> = MutableStateFlow(
        listOf(
            transactionFixture("lunch", TransactionType.Spend, 1_000L, AUGUST, category = FOOD),
            transactionFixture("dinner", TransactionType.Spend, 2_000L, AUGUST, category = FOOD),
            transactionFixture("gift", TransactionType.Spend, 300L, AUGUST),
            transactionFixture("refund", TransactionType.Income, 5_000L, AUGUST, category = FOOD_INCOME),
            transactionFixture("july lunch", TransactionType.Spend, 700L, JULY, category = FOOD),
        ),
    )
    private val today: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, Month.AUGUST, 31))

    @Test
    fun `the app opens on the list`() = runTest(dispatcher) {
        assertEquals(LedgerView.List, openMonth().state.value.shownView)
    }

    @Test
    fun `nothing is grouped until the categories are chosen`() = runTest(dispatcher) {
        val state: SeeTransactionsUiState = openMonth().state.value

        assertTrue(state.days.isNotEmpty())
        assertNull(state.categories)
    }

    @Test
    fun `the spend subtotals add up to what the month spent`() = runTest(dispatcher) {
        val state: SeeTransactionsUiState = openCategories().state.value

        assertEquals(Money(3_300L), state.summary?.spend)
        assertEquals(3_300L, state.subtotalOf(TransactionType.Spend))
    }

    @Test
    fun `the income subtotals add up to what the month earned`() = runTest(dispatcher) {
        val state: SeeTransactionsUiState = openCategories().state.value

        assertEquals(Money(5_000L), state.summary?.income)
        assertEquals(5_000L, state.subtotalOf(TransactionType.Income))
    }

    @Test
    fun `the list stays drawn until its groups arrive`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openMonth()
        val shown: MutableList<LedgerView> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.collect { state: SeeTransactionsUiState ->
                if (state.view == LedgerView.Categories) shown += state.shownView
            }
        }

        vm.onIntent(LedgerViewIntent.OnViewSelected(LedgerView.Categories))
        advanceUntilIdle()

        assertEquals(listOf(LedgerView.List, LedgerView.Categories), shown)
    }

    @Test
    fun `a search narrows the groups to the movements it finds`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openCategories()

        vm.onIntent(SeeTransactionsIntent.OnQueryChanged("lunch"))
        advanceUntilIdle()

        assertEquals(1_700L, vm.state.value.subtotalOf(TransactionType.Spend))
    }

    @Test
    fun `a category filter leaves its group alone`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openCategories()

        vm.onIntent(SeeTransactionsIntent.OnCategorySelected(FOOD.categoryId.value))
        advanceUntilIdle()

        assertEquals(listOf(FOOD_KEY), vm.state.value.categories?.map(CategoryGroup::key))
    }

    @Test
    fun `the view stays chosen when the month changes`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openCategories()

        vm.onIntent(SeeTransactionsIntent.OnMonthSelected(JULY))
        advanceUntilIdle()

        assertEquals(LedgerView.Categories, vm.state.value.shownView)
        assertEquals(700L, vm.state.value.subtotalOf(TransactionType.Spend))
    }

    @Test
    fun `the view stays chosen on a new day`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openCategories()

        today.value = LocalDate(2026, Month.SEPTEMBER, 1)
        advanceUntilIdle()

        assertEquals(LedgerView.Categories, vm.state.value.view)
    }

    @Test
    fun `an opened category holds its own movements alone`() = runTest(dispatcher) {
        val opened: CategoryGroup = assertNotNull(openFood().state.value.openedCategory)

        assertEquals(
            listOf("lunch", "dinner"),
            opened.days.flatMap { day: DayGroup -> day.transactions.map { it.transactionId } },
        )
    }

    @Test
    fun `closing a category returns to the categories`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openFood()

        vm.onIntent(LedgerViewIntent.OnCategoryClosed)

        assertNull(vm.state.value.openedCategory)
        assertEquals(LedgerView.Categories, vm.state.value.shownView)
    }

    @Test
    fun `another month closes the opened category`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openFood()

        vm.onIntent(SeeTransactionsIntent.OnMonthSelected(JULY))
        advanceUntilIdle()

        assertTrue(FOOD_KEY in vm.state.value.categories.orEmpty().map(CategoryGroup::key))
        assertNull(vm.state.value.openedCategory)
    }

    @Test
    fun `a category left without movements does not open again when one arrives`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openFood()
        val full: List<TransactionWithCategory> = ledger.value

        ledger.value = full.filterNot { row: TransactionWithCategory -> row.category == FOOD }
        advanceUntilIdle()
        ledger.value = full
        advanceUntilIdle()

        assertTrue(FOOD_KEY in vm.state.value.categories.orEmpty().map(CategoryGroup::key))
        assertNull(vm.state.value.openedCategory)
    }

    @Test
    fun `results cut at the search limit say so`() = runTest(dispatcher) {
        assertTrue(searchOver(SEARCH_RESULT_LIMIT).isCappedAtNewestResults)
    }

    @Test
    fun `results under the search limit are complete`() = runTest(dispatcher) {
        assertFalse(searchOver(SEARCH_RESULT_LIMIT - 1).isCappedAtNewestResults)
    }

    @Test
    fun `a month past the search limit is still complete`() = runTest(dispatcher) {
        ledger.value = lunches(SEARCH_RESULT_LIMIT)

        assertFalse(openCategories().state.value.isCappedAtNewestResults)
    }

    private fun TestScope.searchOver(movements: Int): SeeTransactionsUiState {
        ledger.value = lunches(movements)
        val vm: SeeTransactionsViewModel = openCategories()
        vm.onIntent(SeeTransactionsIntent.OnQueryChanged("lunch"))
        advanceUntilIdle()
        return vm.state.value
    }

    private fun lunches(count: Int): List<TransactionWithCategory> = List(count) { index: Int ->
        transactionFixture("lunch $index", TransactionType.Spend, 100L, AUGUST, category = FOOD)
    }

    private fun TestScope.openMonth(): SeeTransactionsViewModel {
        val vm = SeeTransactionsViewModel(
            categoryRepository = FakeCategoryRepository(FOOD, FOOD_INCOME),
            transactionRepository = FakeTransactionRepository(ledger),
            todayFlow = FakeTodayFlow(today),
            getCategoryGroups = GetCategoryGroups(grouping = dispatcher),
        )
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.openCategories(): SeeTransactionsViewModel {
        val vm: SeeTransactionsViewModel = openMonth()
        vm.onIntent(LedgerViewIntent.OnViewSelected(LedgerView.Categories))
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.openFood(): SeeTransactionsViewModel {
        val vm: SeeTransactionsViewModel = openCategories()
        vm.onIntent(LedgerViewIntent.OnCategoryOpened(FOOD_KEY))
        return vm
    }

    private fun SeeTransactionsUiState.subtotalOf(type: TransactionType): Long = categories.orEmpty()
        .filter { group: CategoryGroup -> group.key.type == type }
        .sumOf { group: CategoryGroup -> group.subtotal.cents }
}
