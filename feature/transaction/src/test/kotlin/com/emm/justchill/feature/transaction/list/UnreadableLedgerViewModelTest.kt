package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.RecoveringRead
import com.emm.justchill.core.testing.failedRead
import com.emm.justchill.core.testing.readThatFailsAfter
import com.emm.justchill.feature.transaction.list.SeeTransactionsIntent.LedgerViewIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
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

private const val ATTEMPTS_PER_READ: Int = 4
private const val JUST_BEFORE_THE_LAST_TRY_MILLIS: Long = 1_600L
private val AUGUST: YearMonth = YearMonth(2026, Month.AUGUST)
private val JULY: YearMonth = YearMonth(2026, Month.JULY)
private val JUNE: YearMonth = YearMonth(2026, Month.JUNE)
private val FOOD: Category = categoryFixture("food")
private val UNREADABLE: SeeTransactionsEffect = SeeTransactionsEffect.ShowReadError("No pudimos leer tu data")

class UnreadableLedgerViewModelTest {

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val ledger: MutableStateFlow<List<TransactionWithCategory>> = MutableStateFlow(
        listOf(
            transactionFixture("lunch", TransactionType.Spend, 1_000L, AUGUST, category = FOOD),
            transactionFixture("dinner", TransactionType.Spend, 700L, JULY),
        ),
    )
    private val transactions = RecoveringTransactionRepository(FakeTransactionRepository(ledger))
    private val categories: RecoveringRead<List<Category>> = RecoveringRead(listOf(FOOD)).apply { isReadable = true }

    @Test
    fun `a month that cannot be read never says it is empty`() = runTest(dispatcher) {
        transactions.month(AUGUST).isReadable = false
        val vm: SeeTransactionsViewModel = ledgerViewModel()
        val states: List<SeeTransactionsUiState> = recordStates(vm)

        advanceUntilIdle()

        assertEquals(
            listOf(ListDisplayState.Loading, ListDisplayState.Unreadable),
            states.map(SeeTransactionsUiState::listDisplayState).withoutRepeats(),
        )
    }

    @Test
    fun `a search that cannot be read never says it found nothing`() = runTest(dispatcher) {
        transactions.search("lunch").isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()
        val states: List<SeeTransactionsUiState> = recordStates(vm)

        search(vm, "lunch")

        assertEquals(
            listOf(ListDisplayState.Content, ListDisplayState.Loading, ListDisplayState.Unreadable),
            states.map(SeeTransactionsUiState::listDisplayState).withoutRepeats(),
        )
    }

    @Test
    fun `a category filter that cannot be read never says it found nothing`() = runTest(dispatcher) {
        transactions.search("").isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()

        vm.onIntent(SeeTransactionsIntent.OnCategorySelected(FOOD.categoryId.value))
        advanceUntilIdle()

        assertEquals(ListDisplayState.Unreadable, vm.state.value.listDisplayState)
    }

    @Test
    fun `a month that cannot be read is not drawn with the totals of the one before`() = runTest(dispatcher) {
        transactions.month(JULY).isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()
        assertEquals(Money(1_000L), vm.state.value.shownSummary?.spend)

        selectMonth(vm, JULY)

        assertNull(vm.state.value.summary)
        assertEquals(ListDisplayState.Unreadable, vm.state.value.listDisplayState)
    }

    @Test
    fun `the first failed try already takes the month before off the page`() = runTest(dispatcher) {
        transactions.month(JULY).isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()
        assertTrue(vm.state.value.days.isNotEmpty())

        vm.onIntent(SeeTransactionsIntent.OnMonthSelected(JULY))
        runCurrent()

        assertEquals(1, transactions.month(JULY).attempts)
        assertEquals(emptyList(), vm.state.value.days)
    }

    @Test
    fun `a failure is not drawn over the next month while it loads`() = runTest(dispatcher) {
        transactions.month(AUGUST).isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()
        val states: List<SeeTransactionsUiState> = recordStates(vm)

        selectMonth(vm, JULY)

        assertEquals(
            listOf(ListDisplayState.Loading, ListDisplayState.Content),
            states.filter { it.month == JULY }.map(SeeTransactionsUiState::listDisplayState).withoutRepeats(),
        )
    }

    @Test
    fun `a month chosen again is read before its old failure is told again`() = runTest(dispatcher) {
        transactions.month(AUGUST).isReadable = false
        transactions.month(JULY).isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()
        vm.onIntent(SeeTransactionsIntent.OnMonthSelected(JULY))
        runCurrent()
        val states: List<SeeTransactionsUiState> = recordStates(vm)

        selectMonth(vm, AUGUST)

        assertEquals(
            listOf(ListDisplayState.Loading, ListDisplayState.Unreadable),
            states.filter { it.month == AUGUST }.map(SeeTransactionsUiState::listDisplayState).withoutRepeats(),
        )
    }

    @Test
    fun `a letter typed then erased at once leaves the failed search saying so`() = runTest(dispatcher) {
        transactions.search("lunch").isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()
        search(vm, "lunch")

        vm.onIntent(SeeTransactionsIntent.OnQueryChanged("lunche"))
        assertEquals(ListDisplayState.Loading, vm.state.value.listDisplayState)
        search(vm, "lunch")

        assertEquals(ListDisplayState.Unreadable, vm.state.value.listDisplayState)
    }

    @Test
    fun `a search left before it failed is not announced`() = runTest(dispatcher) {
        transactions.search("lunch").isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()
        val effects: List<SeeTransactionsEffect> = recordEffects(vm)
        vm.onIntent(SeeTransactionsIntent.OnQueryChanged("lunch"))
        testScheduler.advanceTimeBy(JUST_BEFORE_THE_LAST_TRY_MILLIS)
        assertEquals(ATTEMPTS_PER_READ - 1, transactions.search("lunch").attempts)

        search(vm, "dinner")

        assertEquals(ATTEMPTS_PER_READ, transactions.search("lunch").attempts)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a failed read of the month is announced once`() = runTest(dispatcher) {
        transactions.month(AUGUST).isReadable = false
        val vm: SeeTransactionsViewModel = ledgerViewModel()
        val effects: List<SeeTransactionsEffect> = recordEffects(vm)

        advanceUntilIdle()

        assertEquals(listOf(UNREADABLE), effects)
    }

    @Test
    fun `returning after a failed read of the month reads it again`() = runTest(dispatcher) {
        transactions.month(AUGUST).isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()

        transactions.month(AUGUST).isReadable = true
        leaveAndReturn(vm)

        assertEquals(listOf("lunch"), vm.state.value.shownIds())
        assertEquals(Money(1_000L), vm.state.value.shownSummary?.spend)
    }

    @Test
    fun `a month read again on return takes its old failure off the page`() = runTest(dispatcher) {
        transactions.month(AUGUST).isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()
        val states: List<SeeTransactionsUiState> = recordStates(vm)

        leaveAndReturn(vm)

        assertEquals(
            listOf(ListDisplayState.Unreadable, ListDisplayState.Loading, ListDisplayState.Unreadable),
            states.map(SeeTransactionsUiState::listDisplayState).withoutRepeats(),
        )
    }

    @Test
    fun `returning after a failed search reads it again`() = runTest(dispatcher) {
        transactions.search("dinner").isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()
        search(vm, "dinner")

        transactions.search("dinner").isReadable = true
        leaveAndReturn(vm)

        assertEquals(listOf("dinner"), vm.state.value.shownIds())
    }

    @Test
    fun `returning after a failed count reads it again`() = runTest(dispatcher) {
        transactions.totals.isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()
        assertTrue(vm.state.value.hasCountReadFailed)

        transactions.totals.isReadable = true
        leaveAndReturn(vm)

        assertEquals(2L, vm.state.value.movementCount)
        assertFalse(vm.state.value.hasCountReadFailed)
    }

    @Test
    fun `returning after a failed read of the categories reads them again`() = runTest(dispatcher) {
        categories.isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()
        assertEquals(FilterCategoriesState.Unreadable, vm.state.value.filterCategoriesState)

        categories.isReadable = true
        leaveAndReturn(vm)

        assertEquals(listOf(FOOD.name), vm.state.value.sheetItems.map(CategorySheetItem::name))
        assertFalse(vm.state.value.hasCategoryReadFailed)
    }

    @Test
    fun `leaving the tab reads nothing`() = runTest(dispatcher) {
        transactions.month(AUGUST).isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()

        changeVisibility(vm, isShown = false)
        advanceUntilIdle()

        assertEquals(ATTEMPTS_PER_READ, transactions.month(AUGUST).attempts)
    }

    @Test
    fun `returning reads again only the part that failed`() = runTest(dispatcher) {
        transactions.month(AUGUST).isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()

        leaveAndReturn(vm)

        assertEquals(2 * ATTEMPTS_PER_READ, transactions.month(AUGUST).attempts)
        assertEquals(
            listOf(1, 1, 1),
            listOf(transactions.totals.attempts, transactions.usageCounts.attempts, categories.attempts),
        )
    }

    @Test
    fun `returning after reads that succeeded reads nothing`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openLedger()

        leaveAndReturn(vm)

        assertEquals(listOf("lunch"), vm.state.value.shownIds())
        assertEquals(
            listOf(1, 1, 1, 1),
            listOf(
                transactions.month(AUGUST).attempts,
                transactions.totals.attempts,
                transactions.usageCounts.attempts,
                categories.attempts,
            ),
        )
    }

    @Test
    fun `returning twice while the reads are being retried starts no second ones`() = runTest(dispatcher) {
        transactions.month(AUGUST).isReadable = false
        transactions.totals.isReadable = false
        categories.isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()

        repeat(2) {
            changeVisibility(vm, isShown = false)
            changeVisibility(vm, isShown = true)
            runCurrent()
        }
        advanceUntilIdle()

        assertEquals(
            List(size = 3) { 2 * ATTEMPTS_PER_READ },
            listOf(transactions.month(AUGUST).attempts, transactions.totals.attempts, categories.attempts),
        )
    }

    @Test
    fun `a second failure on return says so once more`() = runTest(dispatcher) {
        transactions.month(AUGUST).isReadable = false
        val vm: SeeTransactionsViewModel = ledgerViewModel()
        val effects: List<SeeTransactionsEffect> = recordEffects(vm)
        advanceUntilIdle()

        leaveAndReturn(vm)

        assertEquals(listOf(UNREADABLE, UNREADABLE), effects)
    }

    @Test
    fun `a read that fails while the tab is hidden leaves no message for the return`() = runTest(dispatcher) {
        transactions.month(AUGUST).isReadable = false
        val vm: SeeTransactionsViewModel = ledgerViewModel()
        val effects: List<SeeTransactionsEffect> = recordEffects(vm)
        changeVisibility(vm, isShown = false)
        advanceUntilIdle()
        assertTrue(vm.state.value.hasRowsReadFailed)

        transactions.month(AUGUST).isReadable = true
        changeVisibility(vm, isShown = true)
        advanceUntilIdle()

        assertEquals(emptyList(), effects)
        assertEquals(listOf("lunch"), vm.state.value.shownIds())
    }

    @Test
    fun `a month keeps its rows when a later read fails`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openLedger(MonthLostAfterItsRows(ledger))

        assertTrue(vm.state.value.hasRowsReadFailed)
        assertEquals(listOf("lunch"), vm.state.value.shownIds())
        assertEquals(Money(1_000L), vm.state.value.shownSummary?.spend)
    }

    @Test
    fun `a later failed read is announced once`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = ledgerViewModel(MonthLostAfterItsRows(ledger))
        val effects: List<SeeTransactionsEffect> = recordEffects(vm)

        advanceUntilIdle()

        assertEquals(listOf(UNREADABLE), effects)
    }

    @Test
    fun `the rows a month kept can still be grouped by category`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openLedger(MonthLostAfterItsRows(ledger))

        vm.onIntent(LedgerViewIntent.OnViewSelected(LedgerView.Categories))
        advanceUntilIdle()

        assertEquals(listOf(FOOD.name), vm.state.value.categories?.map(CategoryGroup::name))
    }

    @Test
    fun `an opened category stays open when a return cannot read its month again`() = runTest(dispatcher) {
        val vm: SeeTransactionsViewModel = openLedger(MonthLostAfterItsRows(ledger))
        vm.onIntent(LedgerViewIntent.OnViewSelected(LedgerView.Categories))
        advanceUntilIdle()
        val food: CategoryGroup = assertNotNull(vm.state.value.categories).single()
        vm.onIntent(LedgerViewIntent.OnGroupOpened(food.key))

        leaveAndReturn(vm)

        assertEquals(food, vm.state.value.openedCategory)
    }

    @Test
    fun `a category chosen after the categories were lost still names the filter`() = runTest(dispatcher) {
        val lost: CompletableDeferred<Unit> = CompletableDeferred()
        val vm: SeeTransactionsViewModel = openLedger(categoryRepository = LosableCategories(listOf(FOOD), lost))
        lost.complete(Unit)
        advanceUntilIdle()
        assertTrue(vm.state.value.hasCategoryReadFailed)

        vm.onIntent(SeeTransactionsIntent.OnCategorySelected(FOOD.categoryId.value))
        advanceUntilIdle()

        assertEquals(FOOD.name, vm.state.value.activeCategory?.name)
    }

    @Test
    fun `an empty month still says so when the count cannot be read`() = runTest(dispatcher) {
        transactions.totals.isReadable = false
        val vm: SeeTransactionsViewModel = openLedger()

        selectMonth(vm, JUNE)

        assertEquals(ListDisplayState.EmptyMonth, vm.state.value.listDisplayState)
    }

    private fun ledgerViewModel(
        transactionRepository: TransactionRepository = transactions,
        categoryRepository: CategoryRepository = RecoveringCategoryRepository(categories),
    ): SeeTransactionsViewModel = SeeTransactionsViewModel(
        categoryRepository = categoryRepository,
        transactionRepository = transactionRepository,
        todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.AUGUST, 31))),
        getLedgerGroups = GetLedgerGroups(grouping = dispatcher),
    )

    private fun TestScope.openLedger(
        transactionRepository: TransactionRepository = transactions,
        categoryRepository: CategoryRepository = RecoveringCategoryRepository(categories),
    ): SeeTransactionsViewModel {
        val vm: SeeTransactionsViewModel = ledgerViewModel(transactionRepository, categoryRepository)
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.selectMonth(vm: SeeTransactionsViewModel, month: YearMonth) {
        vm.onIntent(SeeTransactionsIntent.OnMonthSelected(month))
        advanceUntilIdle()
    }

    private fun TestScope.search(vm: SeeTransactionsViewModel, query: String) {
        vm.onIntent(SeeTransactionsIntent.OnQueryChanged(query))
        advanceUntilIdle()
    }

    private fun changeVisibility(vm: SeeTransactionsViewModel, isShown: Boolean) {
        vm.onIntent(SeeTransactionsIntent.ScreenVisibilityChanged(isShown))
    }

    private fun TestScope.leaveAndReturn(vm: SeeTransactionsViewModel) {
        changeVisibility(vm, isShown = false)
        advanceUntilIdle()
        changeVisibility(vm, isShown = true)
        advanceUntilIdle()
    }

    private fun TestScope.recordStates(vm: SeeTransactionsViewModel): List<SeeTransactionsUiState> {
        val states: MutableList<SeeTransactionsUiState> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect { states += it } }
        return states
    }

    private fun TestScope.recordEffects(vm: SeeTransactionsViewModel): List<SeeTransactionsEffect> {
        val effects: MutableList<SeeTransactionsEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect { effects += it } }
        return effects
    }

    private fun SeeTransactionsUiState.shownIds(): List<String> =
        days.flatMap { day: DayGroup -> day.transactions.map { it.transactionId } }

    private fun <T> List<T>.withoutRepeats(): List<T> =
        filterIndexed { index: Int, value: T -> index == 0 || value != this[index - 1] }

    private class MonthLostAfterItsRows(private val ledger: MutableStateFlow<List<TransactionWithCategory>>) :
        TransactionRepository by FakeTransactionRepository(ledger) {

        override fun fetchAllWithCategoryInRange(
            startInclusive: String,
            endExclusive: String,
        ): Flow<List<TransactionWithCategory>> = readThatFailsAfter(
            ledger.value.filter { row -> row.occurredAt.date.toString() in startInclusive..<endExclusive },
        )
    }

    private class LosableCategories(private val categories: List<Category>, private val lost: Deferred<Unit>) :
        CategoryRepository by FakeCategoryRepository() {

        override fun all(): Flow<List<Category>> = flow {
            if (!lost.isCompleted) emit(categories)
            lost.await()
            emitAll(failedRead())
        }
    }
}
