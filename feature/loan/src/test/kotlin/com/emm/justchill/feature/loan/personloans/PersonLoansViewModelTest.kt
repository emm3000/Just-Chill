package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.testing.FakePersonLoansRepository
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.RecoveringRead
import com.emm.justchill.core.testing.failedRead
import com.emm.justchill.core.testing.readThatFailsAfter
import com.emm.justchill.core.testing.unfinishedRead
import com.emm.justchill.feature.loan.FailedRead
import com.emm.justchill.feature.loan.today
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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

private typealias Loans = List<LoanWithPayments>

@OptIn(ExperimentalCoroutinesApi::class)
class PersonLoansViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val dates: MutableStateFlow<LocalDate> = MutableStateFlow(today)

    @Test
    fun `the page reads the person it was opened for`() = runTest {
        val keysRead: MutableList<String> = mutableListOf()
        val repository = FakePersonLoansRepository { personKey: String ->
            keysRead += personKey
            unfinishedRead()
        }
        PersonLoansViewModel("ana torres", "Ana", LoanDirection.Lent, repository, FakeTodayFlow(dates))
        advanceUntilIdle()

        assertEquals(listOf("ana torres"), keysRead)
    }

    @Test
    fun `the person is named before the read ends`() = runTest {
        val viewModel: PersonLoansViewModel = pageOver { unfinishedRead() }
        advanceUntilIdle()

        assertEquals("Ana" to PersonLoansPageUi.Loading, viewModel.state.value.run { personName to page })
    }

    @Test
    fun `the name is the one on the latest debt of either direction`() = runTest {
        val older: LoanWithPayments = concertTickets.changeLoan { copy(personName = "ana torres") }
        val latest: LoanWithPayments = airportTaxi.changeLoan { copy(personName = "ANA TORRES") }
        val viewModel: PersonLoansViewModel = pageOver { flowOf(listOf(older, latest)) }
        advanceUntilIdle()

        assertEquals("ANA TORRES", viewModel.state.value.personName)
    }

    @Test
    fun `the name outlives the last debt`() = runTest {
        val loans: MutableStateFlow<Loans> = MutableStateFlow(listOf(concertTickets))
        val viewModel: PersonLoansViewModel = pageOver { loans }
        advanceUntilIdle()

        loans.value = emptyList()
        advanceUntilIdle()

        assertEquals("Ana Torres" to PersonLoansPageUi.Empty, viewModel.state.value.run { personName to page })
    }

    @Test
    fun `a payment noted elsewhere appears by itself`() = runTest {
        val loans: MutableStateFlow<Loans> = MutableStateFlow(listOf(birthdayLunch))
        val viewModel: PersonLoansViewModel = pageOver { loans }
        advanceUntilIdle()

        loans.value = listOf(concertTickets)
        advanceUntilIdle()

        assertEquals(personState(concertTickets).page, viewModel.state.value.page)
    }

    @Test
    fun `a read that failed is never an empty page`() = runTest {
        val viewModel: PersonLoansViewModel = pageOver { failedRead() }
        advanceUntilIdle()

        assertEquals(PersonLoansPageUi.Unreadable(isRetrying = false), viewModel.state.value.page)
    }

    @Test
    fun `a read that fails over debts already read keeps them`() = runTest {
        val viewModel: PersonLoansViewModel = pageOver { readThatFailsAfter(listOf(concertTickets)) }
        advanceUntilIdle()

        assertEquals(personState(concertTickets, failedRead = FailedRead.Stopped).page, viewModel.state.value.page)
    }

    @Test
    fun `trying again says so until the read answers`() = runTest {
        val read: RecoveringRead<Loans> = RecoveringRead(listOf(concertTickets))
        val viewModel: PersonLoansViewModel = pageOver { read.read() }
        advanceUntilIdle()
        val pages: MutableList<PersonLoansPageUi> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect { state -> if (pages.lastOrNull() != state.page) pages += state.page }
        }

        read.isReadable = true
        viewModel.onIntent(PersonLoansIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(
            listOf(
                PersonLoansPageUi.Unreadable(isRetrying = false),
                PersonLoansPageUi.Unreadable(isRetrying = true),
                personState(concertTickets).page,
            ),
            pages,
        )
    }

    @Test
    fun `trying again twice reads once`() = runTest {
        val read: RecoveringRead<Loans> = RecoveringRead(emptyList())
        val viewModel: PersonLoansViewModel = pageOver { read.read() }
        advanceUntilIdle()
        val attemptsBefore: Int = read.attempts

        read.isReadable = true
        repeat(2) { viewModel.onIntent(PersonLoansIntent.RetryClicked) }
        advanceUntilIdle()

        assertEquals(1, read.attempts - attemptsBefore)
    }

    @Test
    fun `returning to a page that was read reads nothing again`() = runTest {
        val read: RecoveringRead<Loans> = RecoveringRead(listOf(concertTickets))
        read.isReadable = true
        val viewModel: PersonLoansViewModel = pageOver { read.read() }
        advanceUntilIdle()

        viewModel.onIntent(PersonLoansIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(1, read.attempts)
    }

    @Test
    fun `at midnight a debt of today becomes one of yesterday`() = runTest {
        val viewModel: PersonLoansViewModel = pageOver { flowOf(listOf(lent("new", 100L, today))) }
        advanceUntilIdle()
        val before: String? = viewModel.progress()

        dates.value = today.plus(1, DateTimeUnit.DAY)
        advanceUntilIdle()

        assertEquals(listOf<String?>("Desde hoy", "Desde ayer"), listOf(before, viewModel.progress()))
    }

    @Test
    fun `the message asks for what is left of every debt`() = runTest {
        assertEquals(
            listOf<PersonLoansEffect>(
                PersonLoansEffect.SharePaymentRequest("Me debes S/\u00A0245.00, ¿me yapeas?"),
            ),
            effectsOf(PersonLoansIntent.PaymentRequestClicked) { flowOf(listOf(concertTickets, birthdayLunch)) },
        )
    }

    @Test
    fun `what the reader owes is never asked for`() = runTest {
        assertEquals(
            emptyList(),
            effectsOf(PersonLoansIntent.PaymentRequestClicked, direction = LoanDirection.Borrowed) {
                flowOf(listOf(concertTickets, airportTaxi))
            },
        )
    }

    @Test
    fun `a settled person is never asked`() = runTest {
        assertEquals(
            emptyList(),
            effectsOf(PersonLoansIntent.PaymentRequestClicked) { flowOf(listOf(paidSneakers)) },
        )
    }

    @Test
    fun `an amount that may be old is never asked for`() = runTest {
        assertEquals(
            emptyList(),
            effectsOf(PersonLoansIntent.PaymentRequestClicked) { readThatFailsAfter(listOf(concertTickets)) },
        )
    }

    @Test
    fun `a double tap shares one message`() = runTest {
        val viewModel: PersonLoansViewModel = pageOver { flowOf(listOf(concertTickets)) }
        val effects: List<PersonLoansEffect> = recordEffects(viewModel)
        advanceUntilIdle()

        repeat(2) { viewModel.onIntent(PersonLoansIntent.PaymentRequestClicked) }
        runCurrent()

        assertEquals(1, effects.size)
    }

    @Test
    fun `the message is shared again once the page is back`() = runTest {
        val viewModel: PersonLoansViewModel = pageOver { flowOf(listOf(concertTickets)) }
        val effects: List<PersonLoansEffect> = recordEffects(viewModel)
        advanceUntilIdle()

        viewModel.onIntent(PersonLoansIntent.PaymentRequestClicked)
        viewModel.onIntent(PersonLoansIntent.ScreenResumed)
        viewModel.onIntent(PersonLoansIntent.PaymentRequestClicked)
        runCurrent()

        assertEquals(2, effects.size)
    }

    @Test
    fun `noting a payment opens the oldest debt with something left`() = runTest {
        assertEquals(
            listOf<PersonLoansEffect>(PersonLoansEffect.NavigateToLoanDetail("concert")),
            effectsOf(PersonLoansIntent.PaymentClicked) { flowOf(listOf(birthdayLunch, concertTickets)) },
        )
    }

    @Test
    fun `noting what the reader paid opens a debt of theirs`() = runTest {
        assertEquals(
            listOf<PersonLoansEffect>(PersonLoansEffect.NavigateToLoanDetail("taxi")),
            effectsOf(PersonLoansIntent.PaymentClicked, direction = LoanDirection.Borrowed) {
                flowOf(listOf(concertTickets, airportTaxi))
            },
        )
    }

    @Test
    fun `pressing something that happened opens its debt`() = runTest {
        assertEquals(
            listOf<PersonLoansEffect>(PersonLoansEffect.NavigateToLoanDetail("lunch")),
            effectsOf(PersonLoansIntent.LoanClicked("lunch")) { unfinishedRead() },
        )
    }

    @Test
    fun `from what they owe the other way is what the reader owes`() = runTest {
        assertEquals(
            listOf<PersonLoansEffect>(
                PersonLoansEffect.NavigateToOtherDirection("Ana Torres", LoanDirection.Borrowed),
            ),
            effectsOf(PersonLoansIntent.OtherDirectionClicked) { flowOf(listOf(concertTickets, airportTaxi)) },
        )
    }

    @Test
    fun `from what the reader owes the other way is what they owe`() = runTest {
        assertEquals(
            listOf<PersonLoansEffect>(PersonLoansEffect.NavigateToOtherDirection("Ana Torres", LoanDirection.Lent)),
            effectsOf(PersonLoansIntent.OtherDirectionClicked, direction = LoanDirection.Borrowed) {
                flowOf(listOf(concertTickets, airportTaxi))
            },
        )
    }

    private fun pageOver(
        direction: LoanDirection = LoanDirection.Lent,
        read: (String) -> Flow<Loans>,
    ): PersonLoansViewModel =
        PersonLoansViewModel("ana torres", "Ana", direction, FakePersonLoansRepository(read), FakeTodayFlow(dates))

    private fun PersonLoansViewModel.progress(): String? =
        ((state.value.page as? PersonLoansPageUi.Loans)?.summary as? PersonBalanceSummaryUi.Open)?.progress

    private fun TestScope.effectsOf(
        intent: PersonLoansIntent,
        direction: LoanDirection = LoanDirection.Lent,
        read: (String) -> Flow<Loans>,
    ): List<PersonLoansEffect> {
        val viewModel: PersonLoansViewModel = pageOver(direction, read)
        val effects: List<PersonLoansEffect> = recordEffects(viewModel)
        advanceUntilIdle()
        viewModel.onIntent(intent)
        runCurrent()
        return effects
    }

    private fun TestScope.recordEffects(viewModel: PersonLoansViewModel): List<PersonLoansEffect> {
        val effects: MutableList<PersonLoansEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effect.collect { effects += it } }
        return effects
    }
}
