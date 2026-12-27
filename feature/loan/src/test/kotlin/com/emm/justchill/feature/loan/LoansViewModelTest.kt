package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.loan.PersonBalanceUi
import com.emm.justchill.core.presentation.loan.PersonRemainingTone
import com.emm.justchill.core.testing.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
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
    }

    @Test
    fun `nothing is loaded when the read fails`() = runTest {
        every { loanRepository.balancesByPerson() } returns failedRead()
        val viewModel: LoansViewModel = LoansViewModel(loanRepository)
        val effects: List<LoansEffect> = recordEffects(viewModel)

        advanceUntilIdle()

        assertEquals(listOf<LoansEffect>(LoansEffect.ShowError("No pudimos leer tu data")), effects)
        assertFalse(viewModel.state.value.isLoaded)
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

    private fun unfinishedRead(): Flow<Nothing> = flow { awaitCancellation() }

    private fun failedRead(): Flow<Nothing> =
        flow { throw DomainException.DatabaseReadError(RuntimeException("disk I/O error")) }

    private fun <T> readThatFailsAfter(first: T): Flow<T> = flow {
        emit(first)
        throw DomainException.DatabaseReadError(RuntimeException("disk I/O error"))
    }
}
