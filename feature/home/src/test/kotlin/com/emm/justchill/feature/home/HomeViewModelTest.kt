package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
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
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HomeViewModelTest {

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(dispatcher)

    private val today: MutableStateFlow<LocalDate> = MutableStateFlow(december(27))
    private val transactions: FakeTransactionRepository = FakeTransactionRepository(
        spend(november(27), 5_000L),
        spend(december(27), 1_200L),
    )

    @Test
    fun `the answer is the month of today against the month before`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()

        val answer: MonthAnswer = assertNotNull(vm.state.value.answer())
        assertEquals(Money(1_200L), answer.spend)
        assertEquals(Money(-3_800L), assertIs<LineReference.MonthBefore>(answer.reference).difference)
    }

    @Test
    fun `the first movement of the ledger starts the line`() = runTest(dispatcher) {
        transactions.ledger.value = listOf(spend(december(27), 1_200L))

        val vm: HomeViewModel = openHome()

        assertEquals(LineReference.FirstDayOfLedger, vm.state.value.answer()?.reference)
    }

    @Test
    fun `a movement older than the month before keeps the first of this month from starting the line`() =
        runTest(dispatcher) {
            transactions.ledger.value =
                listOf(spend(LocalDate(2026, Month.MARCH, 1), 100L), spend(december(27), 1_200L))

            val vm: HomeViewModel = openHome()

            assertIs<LineReference.MonthBefore>(vm.state.value.answer()?.reference)
        }

    @Test
    fun `a movement dated in a later month does not pass for an older one`() = runTest(dispatcher) {
        transactions.ledger.value =
            listOf(spend(LocalDate(2027, Month.JANUARY, 5), 100L), spend(december(27), 1_200L))

        val vm: HomeViewModel = openHome()

        assertEquals(LineReference.NothingToCompare, vm.state.value.answer()?.reference)
    }

    @Test
    fun `a movement just saved is in the figure`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()

        transactions.ledger.value += spend(december(27), 300L)
        advanceUntilIdle()

        assertEquals(Money(1_500L), vm.state.value.answer()?.spend)
    }

    @Test
    fun `a ledger that grows is not compared before its rows arrive`() = runTest(dispatcher) {
        transactions.ledger.value = listOf(spend(december(27), 1_200L))
        val vm: HomeViewModel = openHome()
        val comparisons: List<Boolean> = recordChanges(vm) { state: HomeUiState ->
            state.answer()?.reference is LineReference.MonthBefore
        }

        transactions.areRowsHeld.value = true
        transactions.ledger.value += spend(december(27), 300L)
        advanceUntilIdle()
        transactions.areRowsHeld.value = false
        advanceUntilIdle()

        assertEquals(Money(1_500L), vm.state.value.answer()?.spend)
        assertEquals(listOf(false), comparisons)
    }

    @Test
    fun `the line grows by a day when midnight passes`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        assertEquals(27, vm.state.value.answer()?.runningSpend?.size)

        today.value = december(28)
        advanceUntilIdle()

        assertEquals(28, vm.state.value.answer()?.runningSpend?.size)
    }

    @Test
    fun `the page moves to the new month when midnight ends this one`() = runTest(dispatcher) {
        today.value = december(31)
        val vm: HomeViewModel = openHome()

        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(YearMonth(2027, Month.JANUARY), vm.state.value.month)
        assertEquals(Money.Zero, vm.state.value.answer()?.spend)
    }

    @Test
    fun `a month that could not be read has no answer`() = runTest(dispatcher) {
        transactions.isReadable.value = false

        val vm: HomeViewModel = openHome()

        assertNotNull(vm.state.value.failure)
        assertNull(vm.state.value.answer())
    }

    @Test
    fun `a page that could not be read still names its month`() = runTest(dispatcher) {
        transactions.isReadable.value = false

        assertEquals(DECEMBER, openHome().state.value.month)
    }

    @Test
    fun `trying again reads the month`() = runTest(dispatcher) {
        transactions.isReadable.value = false
        val vm: HomeViewModel = openHome()
        assertNotNull(vm.state.value.failure)

        transactions.isReadable.value = true
        vm.onIntent(HomeIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(Money(1_200L), vm.state.value.answer()?.spend)
        assertNull(vm.state.value.failure)
    }

    @Test
    fun `trying again is busy until the read answers`() = runTest(dispatcher) {
        transactions.isReadable.value = false
        val vm: HomeViewModel = openHome()
        val retries: List<Boolean> = recordChanges(vm) { state: HomeUiState -> state.failure?.isRetrying == true }

        vm.onIntent(HomeIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(listOf(false, true, false), retries)
    }

    @Test
    fun `trying again keeps the failure on screen while it reads`() = runTest(dispatcher) {
        transactions.isReadable.value = false
        val vm: HomeViewModel = openHome()
        val failures: List<Boolean> = recordChanges(vm) { state: HomeUiState -> state.failure != null }

        transactions.isReadable.value = true
        vm.onIntent(HomeIntent.RetryClicked)
        assertNotNull(vm.state.value.failure)
        advanceUntilIdle()

        assertEquals(listOf(true, false), failures)
    }

    @Test
    fun `trying again twice reads once`() = runTest(dispatcher) {
        transactions.isReadable.value = false
        val vm: HomeViewModel = openHome()
        transactions.isReadable.value = true
        val readsBefore: Int = transactions.ledgerReads

        vm.onIntent(HomeIntent.RetryClicked)
        vm.onIntent(HomeIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(1, transactions.ledgerReads - readsBefore)
    }

    @Test
    fun `the first read is not a retry`() = runTest(dispatcher) {
        val vm = HomeViewModel(transactions, FakeTodayFlow(today))
        val retries: List<Boolean> = recordChanges(vm) { state: HomeUiState -> state.failure?.isRetrying == true }

        advanceUntilIdle()

        assertEquals(listOf(false), retries)
    }

    @Test
    fun `a page shown again reads what had failed`() = runTest(dispatcher) {
        transactions.isReadable.value = false
        val vm: HomeViewModel = openHome()
        assertNull(vm.state.value.answer())

        transactions.isReadable.value = true
        vm.onIntent(HomeIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(Money(1_200L), vm.state.value.answer()?.spend)
    }

    @Test
    fun `a page shown again after midnight names the new month before it can be read`() = runTest(dispatcher) {
        transactions.isReadable.value = false
        val vm: HomeViewModel = openHome()

        today.value = LocalDate(2027, Month.JANUARY, 1)
        vm.onIntent(HomeIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(YearMonth(2027, Month.JANUARY), vm.state.value.month)
        assertNotNull(vm.state.value.failure)
    }

    @Test
    fun `a read that fails later keeps what is on screen`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()

        transactions.isReadable.value = false
        advanceUntilIdle()

        assertNotNull(vm.state.value.failure)
        assertEquals(Money(1_200L), vm.state.value.answer()?.spend)
    }

    @Test
    fun `an empty ledger is not an empty month`() = runTest(dispatcher) {
        transactions.ledger.value = emptyList()

        assertEquals(HomePage.EmptyLedger(december(27)), openHome().state.value.page)
    }

    @Test
    fun `the first movement ends the empty ledger`() = runTest(dispatcher) {
        transactions.ledger.value = emptyList()
        val vm: HomeViewModel = openHome()
        assertIs<HomePage.EmptyLedger>(vm.state.value.page)

        transactions.ledger.value = listOf(spend(december(27), 1_200L))
        advanceUntilIdle()

        assertIs<HomePage.Answered>(vm.state.value.page)
    }

    @Test
    fun `a page still being read passes for neither empty state`() = runTest(dispatcher) {
        transactions.areRowsHeld.value = true
        val vm = HomeViewModel(transactions, FakeTodayFlow(today))
        val pages: MutableList<HomePage?> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { state: HomeUiState -> state.page }.distinctUntilChanged().collect(pages::add)
        }
        advanceUntilIdle()
        transactions.areRowsHeld.value = false
        advanceUntilIdle()

        assertEquals(2, pages.size)
        assertNull(pages.first())
        assertEquals(1, assertIs<HomePage.Answered>(pages.last()).days.size)
    }

    @Test
    fun `today becomes yesterday when midnight passes`() = runTest(dispatcher) {
        val vm: HomeViewModel = openHome()
        assertEquals(listOf("Hoy"), vm.state.value.dayTitles())

        today.value = december(28)
        advanceUntilIdle()

        assertEquals(listOf("Ayer, domingo 27"), vm.state.value.dayTitles())
    }

    @Test
    fun `the days leave with their month at midnight`() = runTest(dispatcher) {
        today.value = december(31)
        val vm: HomeViewModel = openHome()
        assertEquals(1, vm.state.value.dayTitles().size)

        today.value = LocalDate(2027, Month.JANUARY, 1)
        advanceUntilIdle()

        assertEquals(emptyList(), vm.state.value.dayTitles())
    }

    private fun HomeUiState.answer(): MonthAnswer? = (page as? HomePage.Answered)?.answer

    private fun HomeUiState.dayTitles(): List<String> = assertIs<HomePage.Answered>(page).days.map(MonthDayUi::title)

    private fun TestScope.openHome(): HomeViewModel {
        val vm = HomeViewModel(transactions, FakeTodayFlow(today))
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.recordChanges(vm: HomeViewModel, field: (HomeUiState) -> Boolean): List<Boolean> {
        val changes: MutableList<Boolean> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map(field).distinctUntilChanged().collect(changes::add)
        }
        return changes
    }
}
