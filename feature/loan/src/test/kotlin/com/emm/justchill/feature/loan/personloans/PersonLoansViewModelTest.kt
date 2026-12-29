package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.testing.FakePersonLoansRepository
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
import kotlin.test.assertNull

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

        assertEquals(PersonLoansPageUi.Unreadable, viewModel.state.value.page)
    }

    @Test
    fun `a read that fails over debts already read keeps them`() = runTest {
        val viewModel: PersonLoansViewModel = pageOver { readThatFailsAfter(listOf(concertTickets)) }
        advanceUntilIdle()

        assertEquals(personState(concertTickets, hasFailedRead = true).page, viewModel.state.value.page)
    }

    @Test
    fun `a retry goes from the failure to loading and to the debts`() = runTest {
        val read: RecoveringRead<Loans> = RecoveringRead(listOf(concertTickets))
        val viewModel: PersonLoansViewModel = pageOver { read.read() }
        advanceUntilIdle()
        val pages: List<PersonLoansPageUi> = recordPages(viewModel)

        read.isReadable = true
        viewModel.onIntent(PersonLoansIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(
            listOf(
                PersonLoansPageUi.Unreadable,
                PersonLoansPageUi.Loading,
                personState(concertTickets).page,
            ),
            pages,
        )
    }

    @Test
    fun `old debts and their notice stay in sight until the retry answers`() = runTest {
        val repository = FakePersonLoansRepository { readThatFailsAfter(listOf(concertTickets)) }
        val viewModel = PersonLoansViewModel("ana torres", "Ana", LoanDirection.Lent, repository, FakeTodayFlow(dates))
        advanceUntilIdle()
        val pages: List<PersonLoansPageUi> = recordPages(viewModel)

        repository.read = { MutableStateFlow(listOf(birthdayLunch)) }
        viewModel.onIntent(PersonLoansIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(
            listOf(personState(concertTickets, hasFailedRead = true).page, personState(birthdayLunch).page),
            pages,
        )
    }

    @Test
    fun `a page that had no debts never says so while it is read again`() = runTest {
        val viewModel: PersonLoansViewModel = pageOver { readThatFailsAfter(emptyList()) }
        advanceUntilIdle()

        viewModel.onIntent(PersonLoansIntent.RetryClicked)

        assertEquals(PersonLoansPageUi.Loading, viewModel.state.value.page)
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
    fun `asking for the money shows the message without sending it`() = runTest {
        val viewModel: PersonLoansViewModel = pageOver { flowOf(listOf(concertTickets, birthdayLunch)) }
        val effects: List<PersonLoansEffect> = recordEffects(viewModel)
        advanceUntilIdle()

        viewModel.onIntent(PersonLoansIntent.PaymentRequestClicked)
        runCurrent()

        assertEquals(personState(concertTickets, birthdayLunch).paymentRequest, viewModel.state.value.requestText)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `the message is shared as it was shown`() = runTest {
        val viewModel: PersonLoansViewModel = askingOver { flowOf(listOf(concertTickets)) }
        val effects: List<PersonLoansEffect> = recordEffects(viewModel)

        viewModel.onIntent(PersonLoansIntent.PaymentRequestSendClicked(typedText = null))
        runCurrent()

        val shown: String = checkNotNull(viewModel.state.value.requestText)
        assertEquals(listOf<PersonLoansEffect>(PersonLoansEffect.SharePaymentRequest(shown)), effects)
    }

    @Test
    fun `the message starts to be changed from what was shown`() = runTest {
        val viewModel: PersonLoansViewModel = askingOver { flowOf(listOf(concertTickets)) }
        val shown: String? = viewModel.state.value.requestText

        viewModel.onIntent(PersonLoansIntent.PaymentRequestChangeClicked)

        assertEquals(PaymentRequestDraft(shown, isBeingChanged = true), viewModel.state.value.requestDraft)
    }

    @Test
    fun `a changed message is the one that is shared`() = runTest {
        val viewModel: PersonLoansViewModel = askingOver { flowOf(listOf(concertTickets)) }
        val effects: List<PersonLoansEffect> = recordEffects(viewModel)

        viewModel.onIntent(PersonLoansIntent.PaymentRequestChangeClicked)
        viewModel.onIntent(PersonLoansIntent.PaymentRequestSendClicked("Ana, ¿me pagas?"))
        runCurrent()

        assertEquals(listOf<PersonLoansEffect>(PersonLoansEffect.SharePaymentRequest("Ana, ¿me pagas?")), effects)
    }

    @Test
    fun `a changed message is the one that is copied`() = runTest {
        val viewModel: PersonLoansViewModel = askingOver { flowOf(listOf(concertTickets)) }
        val effects: List<PersonLoansEffect> = recordEffects(viewModel)

        viewModel.onIntent(PersonLoansIntent.PaymentRequestChangeClicked)
        viewModel.onIntent(PersonLoansIntent.PaymentRequestCopyClicked("Ana, ¿me pagas?"))
        runCurrent()

        assertEquals(listOf<PersonLoansEffect>(PersonLoansEffect.CopyPaymentRequest("Ana, ¿me pagas?")), effects)
    }

    @Test
    fun `a text that no field shows is not the one that is shared`() = runTest {
        val viewModel: PersonLoansViewModel = askingOver { flowOf(listOf(concertTickets)) }
        val effects: List<PersonLoansEffect> = recordEffects(viewModel)

        viewModel.onIntent(PersonLoansIntent.PaymentRequestSendClicked("Otra cosa"))
        runCurrent()

        val asked: String = checkNotNull(personState(concertTickets).paymentRequest)
        assertEquals(listOf<PersonLoansEffect>(PersonLoansEffect.SharePaymentRequest(asked)), effects)
    }

    @Test
    fun `a text told late does not stay in a message that nobody is changing`() = runTest {
        val viewModel: PersonLoansViewModel = askingOver { flowOf(listOf(concertTickets)) }

        viewModel.onIntent(PersonLoansIntent.PaymentRequestTextChanged("Otra cosa"))

        assertEquals(PaymentRequestDraft(), viewModel.state.value.requestDraft)
    }

    @Test
    fun `nothing told after the debt was paid changes the page`() = runTest {
        val loans: MutableStateFlow<Loans> = MutableStateFlow(listOf(concertTickets))
        val viewModel: PersonLoansViewModel = askingOver { loans }
        val effects: List<PersonLoansEffect> = recordEffects(viewModel)
        viewModel.onIntent(PersonLoansIntent.PaymentRequestChangeClicked)
        loans.value = listOf(paidSneakers)
        advanceUntilIdle()
        val settled: PersonLoansUiState = viewModel.state.value

        listOf(
            PersonLoansIntent.PaymentRequestTextChanged("Otra cosa"),
            PersonLoansIntent.PaymentRequestSendClicked("Otra cosa"),
            PersonLoansIntent.PaymentRequestCopyClicked("Otra cosa"),
        ).forEach(viewModel::onIntent)
        runCurrent()

        assertEquals(settled, viewModel.state.value)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a message with nothing in it goes nowhere`() = runTest {
        val viewModel: PersonLoansViewModel = askingOver { flowOf(listOf(concertTickets)) }
        val effects: List<PersonLoansEffect> = recordEffects(viewModel)

        viewModel.onIntent(PersonLoansIntent.PaymentRequestChangeClicked)
        viewModel.onIntent(PersonLoansIntent.PaymentRequestSendClicked(" "))
        viewModel.onIntent(PersonLoansIntent.PaymentRequestCopyClicked(" "))
        runCurrent()

        assertEquals(emptyList(), effects)
    }

    @Test
    fun `copying the message closes its sheet`() = runTest {
        val viewModel: PersonLoansViewModel = askingOver { flowOf(listOf(concertTickets)) }
        val effects: List<PersonLoansEffect> = recordEffects(viewModel)
        val shown: String = checkNotNull(viewModel.state.value.requestText)

        repeat(2) { viewModel.onIntent(PersonLoansIntent.PaymentRequestCopyClicked(typedText = null)) }
        runCurrent()

        assertEquals(listOf<PersonLoansEffect>(PersonLoansEffect.CopyPaymentRequest(shown)), effects)
        assertNull(viewModel.state.value.requestDraft)
    }

    @Test
    fun `a dismissed message starts again from the debts`() = runTest {
        val viewModel: PersonLoansViewModel = askingOver { flowOf(listOf(concertTickets)) }
        viewModel.onIntent(PersonLoansIntent.PaymentRequestChangeClicked)
        viewModel.onIntent(PersonLoansIntent.PaymentRequestTextChanged("Otra cosa"))

        viewModel.onIntent(PersonLoansIntent.PaymentRequestDismissed)
        assertNull(viewModel.state.value.requestText)
        viewModel.onIntent(PersonLoansIntent.PaymentRequestClicked)

        assertEquals(personState(concertTickets).paymentRequest, viewModel.state.value.requestText)
    }

    @Test
    fun `what the reader owes is never asked for`() = runTest {
        val viewModel: PersonLoansViewModel =
            askingOver(LoanDirection.Borrowed) { flowOf(listOf(concertTickets, airportTaxi)) }

        assertNull(viewModel.state.value.requestDraft)
    }

    @Test
    fun `a settled person is never asked`() = runTest {
        assertNull(askingOver { flowOf(listOf(paidSneakers)) }.state.value.requestDraft)
    }

    @Test
    fun `an amount that may be old is never asked for`() = runTest {
        assertNull(askingOver { readThatFailsAfter(listOf(concertTickets)) }.state.value.requestDraft)
    }

    @Test
    fun `a message whose debt was paid meanwhile is not shown any more`() = runTest {
        val loans: MutableStateFlow<Loans> = MutableStateFlow(listOf(concertTickets))
        val viewModel: PersonLoansViewModel = askingOver { loans }
        val before: PaymentRequestDraft? = viewModel.state.value.requestDraft

        loans.value = listOf(paidSneakers)
        advanceUntilIdle()

        assertEquals(PaymentRequestDraft(), before)
        assertNull(viewModel.state.value.requestDraft)
    }

    @Test
    fun `a double tap shares one message`() = runTest {
        val viewModel: PersonLoansViewModel = askingOver { flowOf(listOf(concertTickets)) }
        val effects: List<PersonLoansEffect> = recordEffects(viewModel)

        repeat(2) { viewModel.onIntent(PersonLoansIntent.PaymentRequestSendClicked(typedText = null)) }
        runCurrent()

        assertEquals(1, effects.size)
    }

    @Test
    fun `the message is shared again once the page is back`() = runTest {
        val viewModel: PersonLoansViewModel = askingOver { flowOf(listOf(concertTickets)) }
        val effects: List<PersonLoansEffect> = recordEffects(viewModel)

        viewModel.onIntent(PersonLoansIntent.PaymentRequestSendClicked(typedText = null))
        viewModel.onIntent(PersonLoansIntent.ScreenResumed)
        viewModel.onIntent(PersonLoansIntent.PaymentRequestSendClicked(typedText = null))
        runCurrent()

        assertEquals(2, effects.size)
    }

    @Test
    fun `noting a payment opens the pad with the name on the page`() = runTest {
        assertEquals(
            listOf<PersonLoansEffect>(PersonLoansEffect.NavigateToPaymentPad("Ana Torres")),
            effectsOf(PersonLoansIntent.PaymentClicked) { flowOf(listOf(birthdayLunch, concertTickets)) },
        )
    }

    @Test
    fun `pressing something that happened opens its page`() = runTest {
        assertEquals(
            listOf<PersonLoansEffect>(PersonLoansEffect.OpenRecord(LoanRecord.Debt(LoanId("lunch")))),
            effectsOf(PersonLoansIntent.RecordClicked(LoanRecord.Debt(LoanId("lunch")))) { unfinishedRead() },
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

    private fun TestScope.recordPages(viewModel: PersonLoansViewModel): List<PersonLoansPageUi> {
        val pages: MutableList<PersonLoansPageUi> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect { state -> if (pages.lastOrNull() != state.page) pages += state.page }
        }
        return pages
    }

    private fun pageOver(
        direction: LoanDirection = LoanDirection.Lent,
        read: (String) -> Flow<Loans>,
    ): PersonLoansViewModel =
        PersonLoansViewModel("ana torres", "Ana", direction, FakePersonLoansRepository(read), FakeTodayFlow(dates))

    private fun TestScope.askingOver(
        direction: LoanDirection = LoanDirection.Lent,
        read: (String) -> Flow<Loans>,
    ): PersonLoansViewModel {
        val viewModel: PersonLoansViewModel = pageOver(direction, read)
        advanceUntilIdle()
        viewModel.onIntent(PersonLoansIntent.PaymentRequestClicked)
        return viewModel
    }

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
