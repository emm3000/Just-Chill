package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PersonLoansViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val loanRepository = mockk<LoanRepository>()

    @Suppress("LongParameterList")
    private fun loanBalance(
        loanId: String = "loan-1",
        personName: String = "Ana",
        principal: Long = 100_000L,
        totalDue: Long = 110_000L,
        paidSoFar: Long = 10_000L,
        lentAt: String = "2026-08-10T12:00:00",
    ) = LoanBalance(
        loan = Loan(
            id = LoanId(loanId),
            personName = personName,
            personKey = "ana",
            principal = Money(principal),
            interestBps = 250,
            totalDue = Money(totalDue),
            note = "",
            lentAt = LocalDateTime.parse(lentAt),
        ),
        paidSoFar = Money(paidSoFar),
    )

    private fun viewModel(): PersonLoansViewModel = PersonLoansViewModel("ana", "Ana", loanRepository)

    @Test
    fun `loansWithBalance maps loans with their balances and reads the person's name off them`() = runTest {
        every { loanRepository.loansWithBalance("ana") } returns flowOf(listOf(loanBalance()))

        val vm = viewModel()
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals("Ana", state.personName)
        val row = state.loans.single()
        assertEquals("loan-1", row.loanId)
        assertEquals("S/\u00A01,000.00", row.principal)
        assertEquals("S/\u00A01,100.00", row.totalDue)
        assertEquals("S/\u00A0100.00", row.paidSoFar)
        assertEquals("S/\u00A01,000.00", row.remaining)
        assertEquals("10 de agosto de 2026", row.readableLentAt)
    }

    @Test
    fun `the page's totals come from the person's loans`() = runTest {
        every { loanRepository.loansWithBalance("ana") } returns flowOf(
            listOf(loanBalance(loanId = "loan-1"), loanBalance(loanId = "loan-2")),
        )

        val vm: PersonLoansViewModel = viewModel()
        advanceUntilIdle()

        val totals: PersonTotalsUi? = vm.state.value.totals
        assertEquals("+S/\u00A02,000.00", totals?.balance?.remaining)
        assertEquals("S/\u00A02,000.00", totals?.principal)
        assertEquals("S/\u00A02,200.00", totals?.totalDueWithInterest)
        assertEquals("S/\u00A0200.00", totals?.paidSoFar)
    }

    @Test
    fun `the totals leave with the person's last loan`() = runTest {
        val loans: MutableStateFlow<List<LoanBalance>> = MutableStateFlow(listOf(loanBalance()))
        every { loanRepository.loansWithBalance("ana") } returns loans
        val vm: PersonLoansViewModel = viewModel()
        advanceUntilIdle()
        assertNotNull(vm.state.value.totals)

        loans.value = emptyList()
        advanceUntilIdle()

        assertNull(vm.state.value.totals)
    }

    @Test
    fun `personName survives its last loan being deleted`() = runTest {
        every { loanRepository.loansWithBalance("ana") } returns flowOf(listOf(loanBalance()), emptyList())

        val vm = viewModel()
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals("Ana", state.personName)
        assertTrue(state.loans.isEmpty())
    }

    @Test
    fun `loans reflects a new balance emission without any explicit refresh intent`() = runTest {
        every { loanRepository.loansWithBalance("ana") } returns flowOf(
            listOf(loanBalance(paidSoFar = 10_000L)),
            listOf(loanBalance(paidSoFar = 50_000L)),
        )

        val vm = viewModel()
        advanceUntilIdle()

        val row = vm.state.value.loans.single()
        assertEquals("S/\u00A0500.00", row.paidSoFar)
        assertEquals("S/\u00A0600.00", row.remaining)
    }

    @Test
    fun `a failed loansWithBalance read emits ShowError instead of leaving the list empty`() = runTest {
        every { loanRepository.loansWithBalance("ana") } returns
            flow { throw DomainException.DatabaseError(RuntimeException("disk full")) }
        val vm = viewModel()
        val effects = mutableListOf<PersonLoansEffect>()
        val job = launch { vm.effect.collect { effects.add(it) } }

        advanceUntilIdle()

        assertTrue(effects.any { it is PersonLoansEffect.ShowError })
        job.cancel()
    }

    @Test
    fun `OnLoanClick emits NavigateToLoanDetail with the clicked loan id`() = runTest {
        every { loanRepository.loansWithBalance("ana") } returns flowOf(emptyList())
        val vm = viewModel()
        val effects = mutableListOf<PersonLoansEffect>()
        val job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(PersonLoansIntent.OnLoanClick("loan-9"))
        advanceUntilIdle()

        assertTrue(effects.any { it == PersonLoansEffect.NavigateToLoanDetail("loan-9") })
        job.cancel()
    }

    @Test
    fun `nothing is loaded until the read ends`() = runTest {
        every { loanRepository.loansWithBalance("ana") } returns unfinishedRead()
        val vm: PersonLoansViewModel = viewModel()

        advanceUntilIdle()

        assertFalse(vm.state.value.isLoaded)
    }

    @Test
    fun `nothing is loaded when the read fails`() = runTest {
        every { loanRepository.loansWithBalance("ana") } returns failedRead()
        val vm: PersonLoansViewModel = viewModel()
        val effects: List<PersonLoansEffect> = recordEffects(vm)

        advanceUntilIdle()

        assertEquals(listOf<PersonLoansEffect>(PersonLoansEffect.ShowError("No pudimos leer tu data")), effects)
        assertFalse(vm.state.value.isLoaded)
    }

    @Test
    fun `the person is named before the read ends`() = runTest {
        every { loanRepository.loansWithBalance("ana") } returns unfinishedRead()

        val vm: PersonLoansViewModel = viewModel()

        assertEquals("Ana", vm.state.value.personName)
    }

    @Test
    fun `a person read as owing no loan is loaded`() = runTest {
        every { loanRepository.loansWithBalance("ana") } returns flowOf(emptyList())
        val vm: PersonLoansViewModel = viewModel()

        advanceUntilIdle()

        assertTrue(vm.state.value.isLoaded)
    }

    @Test
    fun `a read that fails after one that succeeded keeps the loans`() = runTest {
        every { loanRepository.loansWithBalance("ana") } returns readThatFailsAfter(listOf(loanBalance()))
        val vm: PersonLoansViewModel = viewModel()
        val effects: List<PersonLoansEffect> = recordEffects(vm)

        advanceUntilIdle()

        assertEquals(listOf<PersonLoansEffect>(PersonLoansEffect.ShowError("No pudimos leer tu data")), effects)
        assertTrue(vm.state.value.isLoaded)
        assertEquals(listOf("loan-1"), vm.state.value.loans.map { it.loanId })
        assertNotNull(vm.state.value.totals)
    }

    private fun TestScope.recordEffects(viewModel: PersonLoansViewModel): List<PersonLoansEffect> {
        val effects: MutableList<PersonLoansEffect> = mutableListOf()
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
