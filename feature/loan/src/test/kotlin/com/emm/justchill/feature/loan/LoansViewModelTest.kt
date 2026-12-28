package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.loan.PersonBalanceUi
import com.emm.justchill.core.presentation.loan.PersonRemainingTone
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.RecoveringRead
import com.emm.justchill.core.testing.failedRead
import com.emm.justchill.core.testing.readThatFailsAfter
import com.emm.justchill.core.testing.unfinishedRead
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LoansViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val loanRepository: LoanRepository = mockk<LoanRepository>()

    @Test
    fun `balancesByPerson maps to PersonBalanceUi with the money signed positive`() = runTest {
        every { loanRepository.balancesByPerson() } returns flowOf(
            listOf(PersonBalance(personKey = "ana", personName = "Ana", remaining = Money(150_000L))),
        )

        val viewModel = LoansViewModel(loanRepository)
        advanceUntilIdle()

        val person: PersonBalanceUi = viewModel.state.value.people.single()
        assertEquals("ana", person.personKey)
        assertEquals("Ana", person.personName)
        assertEquals("+S/\u00A01,500.00", person.remaining)
        assertEquals(PersonRemainingTone.Positive, person.tone)
    }

    @Test
    fun `an empty ledger leaves people empty, then reflects a later push`() = runTest {
        val balances: MutableStateFlow<List<PersonBalance>> = MutableStateFlow<List<PersonBalance>>(emptyList())
        every { loanRepository.balancesByPerson() } returns balances

        val viewModel = LoansViewModel(loanRepository)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.people.isEmpty())

        balances.value = listOf(PersonBalance(personKey = "ana", personName = "Ana", remaining = Money(150_000L)))
        advanceUntilIdle()

        assertEquals("Ana", viewModel.state.value.people.single().personName)
    }

    @Test
    fun `a failed balancesByPerson read emits ShowError instead of leaving the list empty`() = runTest {
        every { loanRepository.balancesByPerson() } returns
            flow { throw DomainException.DatabaseError(RuntimeException("disk full")) }
        val viewModel = LoansViewModel(loanRepository)
        val effects: MutableList<LoansEffect> = mutableListOf<LoansEffect>()
        val job: Job = launch { viewModel.effect.collect { effects.add(it) } }

        advanceUntilIdle()

        assertTrue(effects.any { it is LoansEffect.ShowError })
        job.cancel()
    }

    @Test
    fun `a locked database is retried, and the same instance keeps taking pushes afterwards`() = runTest {
        val balances: MutableStateFlow<List<PersonBalance>> = MutableStateFlow<List<PersonBalance>>(emptyList())
        var subscriptions: Int = 0
        every { loanRepository.balancesByPerson() } returns flow {
            subscriptions++
            if (subscriptions == 1) throw DomainException.DatabaseError(RuntimeException("database is locked"))
            emitAll(balances)
        }
        val viewModel = LoansViewModel(loanRepository)
        val effects: MutableList<LoansEffect> = mutableListOf<LoansEffect>()
        val job: Job = launch { viewModel.effect.collect { effects.add(it) } }
        advanceUntilIdle()

        assertTrue(effects.isEmpty(), "a failure the retry absorbs never reaches the user")

        balances.value = listOf(PersonBalance(personKey = "ana", personName = "Ana", remaining = Money(150_000L)))
        advanceUntilIdle()

        assertEquals("Ana", viewModel.state.value.people.single().personName)
        job.cancel()
    }

    @Test
    fun `OnAddLoanClick emits NavigateToAddLoan`() = runTest {
        every { loanRepository.balancesByPerson() } returns flowOf(emptyList())
        val viewModel = LoansViewModel(loanRepository)
        val effects: MutableList<LoansEffect> = mutableListOf<LoansEffect>()
        val job: Job = launch { viewModel.effect.collect { effects.add(it) } }

        viewModel.onIntent(LoansIntent.OnAddLoanClick)
        advanceUntilIdle()

        assertTrue(effects.any { it is LoansEffect.NavigateToAddLoan })
        job.cancel()
    }

    @Test
    fun `OnPersonClick emits NavigateToPerson with the person who was tapped`() = runTest {
        every { loanRepository.balancesByPerson() } returns flowOf(emptyList())
        val viewModel = LoansViewModel(loanRepository)
        val effects: MutableList<LoansEffect> = mutableListOf<LoansEffect>()
        val job: Job = launch { viewModel.effect.collect { effects.add(it) } }

        viewModel.onIntent(LoansIntent.OnPersonClick("ana", "Ana"))
        advanceUntilIdle()

        assertTrue(effects.any { it == LoansEffect.NavigateToPerson("ana", "Ana") })
        job.cancel()
    }

    @Test
    fun `nothing is loaded until the read ends`() = runTest {
        every { loanRepository.balancesByPerson() } returns unfinishedRead()
        val viewModel: LoansViewModel = LoansViewModel(loanRepository)

        advanceUntilIdle()

        assertFalse(viewModel.state.value.isLoaded)
        assertFalse(viewModel.state.value.isUnreadable)
    }

    @Test
    fun `a failed read is announced once`() = runTest {
        every { loanRepository.balancesByPerson() } returns failedRead()
        val viewModel: LoansViewModel = LoansViewModel(loanRepository)
        val effects: List<LoansEffect> = recordEffects(viewModel)

        advanceUntilIdle()

        assertEquals(listOf<LoansEffect>(LoansEffect.ShowError("No pudimos leer tu data")), effects)
    }

    @Test
    fun `a failed read leaves the page unreadable`() = runTest {
        every { loanRepository.balancesByPerson() } returns failedRead()
        val viewModel: LoansViewModel = LoansViewModel(loanRepository)

        advanceUntilIdle()

        assertTrue(viewModel.state.value.isUnreadable)
    }

    @Test
    fun `a ledger read as empty is loaded`() = runTest {
        every { loanRepository.balancesByPerson() } returns flowOf(emptyList())
        val viewModel: LoansViewModel = LoansViewModel(loanRepository)

        advanceUntilIdle()

        assertTrue(viewModel.state.value.isLoaded)
    }

    @Test
    fun `a read that fails after one that succeeded keeps the people`() = runTest {
        val ana: PersonBalance = PersonBalance(personKey = "ana", personName = "Ana", remaining = Money(150_000L))
        every { loanRepository.balancesByPerson() } returns readThatFailsAfter(listOf(ana))
        val viewModel: LoansViewModel = LoansViewModel(loanRepository)
        val effects: List<LoansEffect> = recordEffects(viewModel)

        advanceUntilIdle()

        assertEquals(listOf<LoansEffect>(LoansEffect.ShowError("No pudimos leer tu data")), effects)
        assertTrue(viewModel.state.value.isLoaded)
        assertEquals(listOf("Ana"), viewModel.state.value.people.map { it.personName })
    }

    private fun TestScope.recordEffects(viewModel: LoansViewModel): List<LoansEffect> {
        val effects: MutableList<LoansEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effect.collect { effects += it } }
        return effects
    }

    @Test
    fun `returning after a failed read replaces the old balances`() = runTest {
        every { loanRepository.balancesByPerson() } returns readThatFailsAfter(listOf(anaOwing(150_000L)))
        val viewModel: LoansViewModel = LoansViewModel(loanRepository)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.isOutdated)
        every { loanRepository.balancesByPerson() } returns flowOf(listOf(anaOwing(50_000L)))

        leaveAndReturn(viewModel)

        assertEquals(listOf("+S/\u00A0500.00"), viewModel.state.value.people.map { it.remaining })
        assertFalse(viewModel.state.value.isOutdated)
    }

    @Test
    fun `returning after a read that worked reads nothing again`() = runTest {
        val read: RecoveringRead<List<PersonBalance>> = RecoveringRead(emptyList())
        read.isReadable = true
        every { loanRepository.balancesByPerson() } returns read.read()
        val viewModel: LoansViewModel = LoansViewModel(loanRepository)
        advanceUntilIdle()

        leaveAndReturn(viewModel)

        assertTrue(viewModel.state.value.isLoaded)
        assertEquals(1, read.attempts)
    }

    @Test
    fun `returning twice while the read is being retried starts no second read`() = runTest {
        val read: RecoveringRead<List<PersonBalance>> = RecoveringRead(emptyList())
        every { loanRepository.balancesByPerson() } returns read.read()
        val viewModel: LoansViewModel = LoansViewModel(loanRepository)
        advanceUntilIdle()
        val attemptsBeforeLeaving: Int = read.attempts

        repeat(2) {
            viewModel.onIntent(LoansIntent.ScreenVisibilityChanged(isShown = false))
            viewModel.onIntent(LoansIntent.ScreenVisibilityChanged(isShown = true))
            runCurrent()
        }
        advanceUntilIdle()

        assertEquals(attemptsBeforeLeaving, read.attempts - attemptsBeforeLeaving)
    }

    @Test
    fun `leaving after a failed read starts no read`() = runTest {
        val read: RecoveringRead<List<PersonBalance>> = RecoveringRead(emptyList())
        every { loanRepository.balancesByPerson() } returns read.read()
        val viewModel: LoansViewModel = LoansViewModel(loanRepository)
        advanceUntilIdle()
        val attemptsBeforeLeaving: Int = read.attempts

        viewModel.onIntent(LoansIntent.ScreenVisibilityChanged(isShown = false))
        advanceUntilIdle()

        assertTrue(viewModel.state.value.hasReadFailed)
        assertEquals(attemptsBeforeLeaving, read.attempts)
    }

    @Test
    fun `a read that fails under another screen leaves no message for the return`() = runTest {
        every { loanRepository.balancesByPerson() } returns failedRead()
        val viewModel: LoansViewModel = LoansViewModel(loanRepository)
        val effects: List<LoansEffect> = recordEffects(viewModel)

        viewModel.onIntent(LoansIntent.ScreenVisibilityChanged(isShown = false))
        advanceUntilIdle()

        assertTrue(viewModel.state.value.hasReadFailed)
        assertEquals(emptyList(), effects)
    }

    private fun TestScope.leaveAndReturn(viewModel: LoansViewModel) {
        viewModel.onIntent(LoansIntent.ScreenVisibilityChanged(isShown = false))
        advanceUntilIdle()
        viewModel.onIntent(LoansIntent.ScreenVisibilityChanged(isShown = true))
        advanceUntilIdle()
    }

    private fun anaOwing(cents: Long): PersonBalance =
        PersonBalance(personKey = "ana", personName = "Ana", remaining = Money(cents))
}
