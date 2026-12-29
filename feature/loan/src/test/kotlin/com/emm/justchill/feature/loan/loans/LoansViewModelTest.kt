package com.emm.justchill.feature.loan.loans

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.testing.FakePersonBalanceRepository
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.RecoveringRead
import com.emm.justchill.core.testing.failedRead
import com.emm.justchill.core.testing.readThatFailsAfter
import com.emm.justchill.core.testing.unfinishedRead
import com.emm.justchill.feature.loan.today
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class LoansViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val dates: MutableStateFlow<LocalDate> = MutableStateFlow(today)

    @Test
    fun `nothing is said until the read ends`() = runTest {
        val viewModel: LoansViewModel = loansOver { unfinishedRead() }
        advanceUntilIdle()

        assertEquals(LoansPageUi.Loading, viewModel.state.value.page)
    }

    @Test
    fun `a ledger without debts is empty`() = runTest {
        val viewModel: LoansViewModel = loansOver { MutableStateFlow(emptyList()) }
        advanceUntilIdle()

        assertEquals(LoansPageUi.Empty, viewModel.state.value.page)
    }

    @Test
    fun `a debt noted later appears by itself`() = runTest {
        val balances: MutableStateFlow<List<DirectedPersonBalance>> = MutableStateFlow(emptyList())
        val viewModel: LoansViewModel = loansOver { balances }
        advanceUntilIdle()

        balances.value = listOf(lentToAna)
        advanceUntilIdle()

        assertEquals(peopleOf(lentToAna), viewModel.state.value.page)
    }

    @Test
    fun `a read that failed is never an empty page`() = runTest {
        val viewModel: LoansViewModel = loansOver { failedRead() }
        advanceUntilIdle()

        assertEquals(LoansPageUi.Unreadable, viewModel.state.value.page)
    }

    @Test
    fun `a read that fails over an empty page no longer says that nobody owes`() = runTest {
        val viewModel: LoansViewModel = loansOver { readThatFailsAfter(emptyList()) }
        advanceUntilIdle()

        assertEquals(LoansPageUi.Unreadable, viewModel.state.value.page)
    }

    @Test
    fun `a read that fails over people already read keeps them`() = runTest {
        val viewModel: LoansViewModel = loansOver { readThatFailsAfter(listOf(lentToAna, borrowedFromRosa)) }
        advanceUntilIdle()

        assertEquals(
            peopleOf(lentToAna, borrowedFromRosa, hasFailedRead = true),
            viewModel.state.value.page,
        )
    }

    @Test
    fun `a retry goes from the failure to loading and to the people`() = runTest {
        val read: RecoveringRead<List<DirectedPersonBalance>> = RecoveringRead(listOf(lentToAna))
        val viewModel: LoansViewModel = loansOver { read.read() }
        advanceUntilIdle()
        val pages: List<LoansPageUi> = recordPages(viewModel)

        read.isReadable = true
        viewModel.onIntent(LoansIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(
            listOf(
                LoansPageUi.Unreadable,
                LoansPageUi.Loading,
                peopleOf(lentToAna),
            ),
            pages,
        )
    }

    @Test
    fun `old people and their notice stay in sight until the retry answers`() = runTest {
        val repository = FakePersonBalanceRepository { readThatFailsAfter(listOf(lentToAna)) }
        val viewModel = LoansViewModel(repository, FakeTodayFlow(dates))
        advanceUntilIdle()
        val pages: List<LoansPageUi> = recordPages(viewModel)

        repository.read = { MutableStateFlow(listOf(borrowedFromRosa)) }
        viewModel.onIntent(LoansIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(listOf(peopleOf(lentToAna, hasFailedRead = true), peopleOf(borrowedFromRosa)), pages)
    }

    @Test
    fun `a page that had no debts never says so while it is read again`() = runTest {
        val viewModel: LoansViewModel = loansOver { readThatFailsAfter(emptyList()) }
        advanceUntilIdle()

        viewModel.onIntent(LoansIntent.RetryClicked)

        assertEquals(LoansPageUi.Loading, viewModel.state.value.page)
    }

    @Test
    fun `trying again twice reads once`() = runTest {
        val read: RecoveringRead<List<DirectedPersonBalance>> = RecoveringRead(emptyList())
        val viewModel: LoansViewModel = loansOver { read.read() }
        advanceUntilIdle()
        val attemptsBefore: Int = read.attempts

        read.isReadable = true
        repeat(2) { viewModel.onIntent(LoansIntent.RetryClicked) }
        advanceUntilIdle()

        assertEquals(1, read.attempts - attemptsBefore)
    }

    @Test
    fun `a second failure can be tried again`() = runTest {
        val viewModel: LoansViewModel = loansOver { failedRead() }
        advanceUntilIdle()

        viewModel.onIntent(LoansIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(LoansPageUi.Unreadable, viewModel.state.value.page)
    }

    @Test
    fun `returning to a page that failed reads again`() = runTest {
        val read: RecoveringRead<List<DirectedPersonBalance>> = RecoveringRead(listOf(lentToAna))
        val viewModel: LoansViewModel = loansOver { read.read() }
        advanceUntilIdle()

        read.isReadable = true
        viewModel.onIntent(LoansIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(peopleOf(lentToAna), viewModel.state.value.page)
    }

    @Test
    fun `returning to a page that was read reads nothing again`() = runTest {
        val read: RecoveringRead<List<DirectedPersonBalance>> = RecoveringRead(listOf(lentToAna))
        read.isReadable = true
        val viewModel: LoansViewModel = loansOver { read.read() }
        advanceUntilIdle()

        viewModel.onIntent(LoansIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(1, read.attempts)
    }

    @Test
    fun `at midnight a debt of today becomes one of yesterday`() = runTest {
        val notedToday: DirectedPersonBalance =
            open("Ana Torres", lentToAna.direction, cents = 24_500L, since = today)
        val viewModel: LoansViewModel = loansOver { MutableStateFlow(listOf(notedToday)) }
        val pages: List<LoansPageUi> = recordPages(viewModel)
        advanceUntilIdle()

        dates.value = today.plus(1, DateTimeUnit.DAY)
        advanceUntilIdle()

        assertEquals(
            listOf<String?>("Desde hoy", "Desde ayer"),
            pages.filterIsInstance<LoansPageUi.People>().map { it.balances.lent?.people?.single()?.dateLine },
        )
    }

    @Test
    fun `pressing a person opens the direction of the row`() = runTest {
        val viewModel: LoansViewModel = loansOver { unfinishedRead() }
        val effects: List<LoansEffect> = recordEffects(viewModel)

        viewModel.onIntent(LoansIntent.PersonClicked("rosa", "Rosa", LoanDirection.Borrowed))
        runCurrent()

        assertEquals(listOf<LoansEffect>(LoansEffect.NavigateToPerson("rosa", "Rosa", LoanDirection.Borrowed)), effects)
    }

    @Test
    fun `noting a debt opens its form`() = runTest {
        val viewModel: LoansViewModel = loansOver { unfinishedRead() }
        val effects: List<LoansEffect> = recordEffects(viewModel)

        viewModel.onIntent(LoansIntent.AddLoanClicked)
        runCurrent()

        assertEquals(listOf<LoansEffect>(LoansEffect.NavigateToAddLoan), effects)
    }

    private fun loansOver(read: () -> Flow<List<DirectedPersonBalance>>): LoansViewModel =
        LoansViewModel(FakePersonBalanceRepository(read), FakeTodayFlow(dates))

    private fun peopleOf(vararg balances: DirectedPersonBalance, hasFailedRead: Boolean = false): LoansPageUi =
        LoansPageUi.People(balances = balances.toList().toUi(today), hasFailedRead = hasFailedRead)

    private fun TestScope.recordPages(viewModel: LoansViewModel): List<LoansPageUi> {
        val pages: MutableList<LoansPageUi> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect { pages += it.page } }
        return pages
    }

    private fun TestScope.recordEffects(viewModel: LoansViewModel): List<LoansEffect> {
        val effects: MutableList<LoansEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effect.collect { effects += it } }
        return effects
    }
}
