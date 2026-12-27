package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.account.DeleteAccountUseCase
import com.emm.justchill.core.domain.account.UpdateAccountUseCase
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.atTime
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@Suppress("IgnoredReturnValue")
class AccountsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val accountRepository = mockk<AccountRepository>()
    private val transactionRepository = mockk<TransactionRepository>()
    private val loanRepository = mockk<LoanRepository>()
    private val updateAccount = mockk<UpdateAccountUseCase>()
    private val deleteAccount = mockk<DeleteAccountUseCase>()
    private val today = MutableStateFlow(LocalDate(2026, 8, 15))

    private lateinit var viewModel: AccountsViewModel

    private fun accountsViewModel() = AccountsViewModel(
        accountRepository,
        transactionRepository,
        loanRepository,
        updateAccount,
        deleteAccount,
        FakeTodayFlow(today),
    )

    private fun personBalance(
        personKey: String = "juan",
        personName: String = "Juan",
        remaining: Money = Money(10_000L),
    ) = PersonBalance(personKey = personKey, personName = personName, remaining = remaining)

    private val bcp = Account(accountId = AccountId("acc-1"), name = "BCP", type = AccountType.Bank)
    private val cash = Account(accountId = AccountId("acc-2"), name = "Efectivo", type = AccountType.Cash)

    private fun movement(
        id: String,
        account: Account,
        type: TransactionType,
        cents: Long,
        day: LocalDate = LocalDate(2026, 8, 10),
    ) = Transaction(
        transactionId = TransactionId(id),
        type = type,
        amount = Money(cents),
        description = "",
        occurredAt = day.atTime(hour = 12, minute = 0),
        accountId = account.accountId,
        categoryId = null,
    )

    private fun rowFor(account: Account) = viewModel.state.value.accounts.first { it.account == account }

    @Before
    fun setUp() {
        every { accountRepository.all() } returns flowOf(emptyList())
        every { transactionRepository.allInRange(any(), any()) } returns flowOf(emptyList())
        every { loanRepository.balancesByPerson() } returns flowOf(emptyList())
        viewModel = accountsViewModel()
    }

    @Test
    fun `each account nets only its own movements, only from the current month`() = runTest {
        every { accountRepository.all() } returns flowOf(listOf(bcp, cash))
        every { transactionRepository.allInRange(any(), any()) } returns flowOf(
            listOf(
                movement("t-1", bcp, TransactionType.Spend, 19_345L),
                movement("t-2", cash, TransactionType.Spend, 10_000L, day = LocalDate(2026, 7, 31)),
                movement("t-3", cash, TransactionType.Income, 90_000L, day = LocalDate(2026, 9, 1)),
            ),
        )
        viewModel = accountsViewModel()

        advanceUntilIdle()

        assertEquals("−S/\u00A0193.45", rowFor(bcp).net)
        assertEquals(1, rowFor(bcp).movementCount)
        assertEquals("S/\u00A00.00", rowFor(cash).net)
        assertEquals(0, rowFor(cash).movementCount)
        val august = YearMonth(2026, Month.AUGUST)
        verify { transactionRepository.allInRange(august.startInclusiveDay(), august.endExclusiveDay()) }
    }

    @Test
    fun `an account whose income outweighs its spend nets positive, signed`() = runTest {
        every { accountRepository.all() } returns flowOf(listOf(bcp, cash))
        every { transactionRepository.allInRange(any(), any()) } returns flowOf(
            listOf(
                movement("t-1", bcp, TransactionType.Income, 350_000L),
                movement("t-2", bcp, TransactionType.Spend, 50_000L),
                movement("t-3", cash, TransactionType.Spend, 2_550L),
            ),
        )
        viewModel = accountsViewModel()

        advanceUntilIdle()

        assertEquals("+S/\u00A03,000.00", rowFor(bcp).net)
        assertTrue(rowFor(bcp).netIsPositive)
        assertEquals(2, rowFor(bcp).movementCount)
        assertEquals("−S/\u00A025.50", rowFor(cash).net)
        assertFalse(rowFor(cash).netIsPositive)
    }

    @Test
    fun `the header totals the whole month, both directions, across every account`() = runTest {
        every { accountRepository.all() } returns flowOf(listOf(bcp, cash))
        every { transactionRepository.allInRange(any(), any()) } returns flowOf(
            listOf(
                movement("t-1", bcp, TransactionType.Spend, 19_345L),
                movement("t-2", cash, TransactionType.Spend, 2_550L),
                movement("t-3", bcp, TransactionType.Income, 350_000L),
                movement("t-4", cash, TransactionType.Income, 100_000L, day = LocalDate(2026, 7, 2)),
            ),
        )
        viewModel = accountsViewModel()

        advanceUntilIdle()

        assertEquals("S/\u00A0218.95", viewModel.state.value.monthSpent)
        assertEquals("S/\u00A03,500.00", viewModel.state.value.monthIncome)
        assertEquals("+S/\u00A03,281.05", viewModel.state.value.monthNet)
        assertTrue(viewModel.state.value.monthNetIsPositive)
    }

    @Test
    fun `the month follows the clock past midnight, re-attributing what the header counts`() = runTest {
        every { accountRepository.all() } returns flowOf(listOf(bcp))
        every { transactionRepository.allInRange(any(), any()) } returns flowOf(
            listOf(movement("t-1", bcp, TransactionType.Spend, 19_345L, day = LocalDate(2026, 8, 31))),
        )
        viewModel = accountsViewModel()
        advanceUntilIdle()

        assertEquals(YearMonth(2026, Month.AUGUST), viewModel.state.value.month)
        assertEquals("S/\u00A0193.45", viewModel.state.value.monthSpent)
        val august = YearMonth(2026, Month.AUGUST)
        verify { transactionRepository.allInRange(august.startInclusiveDay(), august.endExclusiveDay()) }

        today.value = LocalDate(2026, 9, 1)
        advanceUntilIdle()

        assertEquals(YearMonth(2026, Month.SEPTEMBER), viewModel.state.value.month)
        assertEquals("S/\u00A00.00", viewModel.state.value.monthSpent)
        assertEquals("S/\u00A00.00", rowFor(bcp).net)
        val september = YearMonth(2026, Month.SEPTEMBER)
        verify { transactionRepository.allInRange(september.startInclusiveDay(), september.endExclusiveDay()) }
    }

    @Test
    fun `an account with no movement at all still gets a row`() = runTest {
        every { accountRepository.all() } returns flowOf(listOf(bcp, cash))

        viewModel = accountsViewModel()
        advanceUntilIdle()

        assertEquals(listOf(bcp, cash), viewModel.state.value.accounts.map { it.account })
    }

    @Test
    fun `loansTotalOwed defaults to zero, unsigned, when there are no loans`() = runTest {
        advanceUntilIdle()

        assertEquals("S/\u00A00.00", viewModel.state.value.loans.totalOwed)
        assertEquals(emptyList(), viewModel.state.value.loans.people)
    }

    @Test
    fun `loansTotalOwed is the signed sum of every PersonBalance remaining, not raw cents`() = runTest {
        every { loanRepository.balancesByPerson() } returns flowOf(
            listOf(
                personBalance(personKey = "juan", personName = "Juan", remaining = Money(25_000L)),
                personBalance(personKey = "maria", personName = "María", remaining = Money(10_000L)),
            ),
        )
        viewModel = accountsViewModel()

        advanceUntilIdle()

        assertEquals("+S/\u00A0350.00", viewModel.state.value.loans.totalOwed)
        assertEquals(listOf("Juan", "María"), viewModel.state.value.loans.people)
    }

    @Test
    fun `a settled person owes nothing and so names nobody`() = runTest {
        every { loanRepository.balancesByPerson() } returns flowOf(
            listOf(
                personBalance(personKey = "juan", personName = "Juan", remaining = Money.Zero),
                personBalance(personKey = "maria", personName = "María", remaining = Money(10_000L)),
            ),
        )
        viewModel = accountsViewModel()

        advanceUntilIdle()

        assertEquals(listOf("María"), viewModel.state.value.loans.people)
    }

    @Test
    fun `loansTotalOwed updates when the loans flow re-emits, with no manual refresh`() = runTest {
        val loansFlow = MutableStateFlow<List<PersonBalance>>(emptyList())
        every { loanRepository.balancesByPerson() } returns loansFlow
        viewModel = accountsViewModel()
        advanceUntilIdle()

        assertEquals("S/\u00A00.00", viewModel.state.value.loans.totalOwed)

        loansFlow.value = listOf(personBalance(remaining = Money(50_000L)))
        advanceUntilIdle()

        assertEquals("+S/\u00A0500.00", viewModel.state.value.loans.totalOwed)
    }

    @Test
    fun `debts that cancel to zero total render muted, whoever the people list still names`() = runTest {
        every { loanRepository.balancesByPerson() } returns flowOf(
            listOf(
                personBalance(personKey = "carlos", personName = "Carlos", remaining = Money(50_000L)),
                personBalance(personKey = "diego", personName = "Diego", remaining = Money(-50_000L)),
            ),
        )
        viewModel = accountsViewModel()

        advanceUntilIdle()

        assertEquals("S/\u00A00.00", viewModel.state.value.loans.totalOwed)
        assertFalse(viewModel.state.value.loans.totalOwedIsPositive)
        assertEquals(listOf("Carlos"), viewModel.state.value.loans.people)
    }

    @Test
    fun `no loan or abono moves an account net by one cent, however large the loans flow emits`() = runTest {
        every { accountRepository.all() } returns flowOf(listOf(bcp))
        every { transactionRepository.allInRange(any(), any()) } returns flowOf(
            listOf(movement("t-1", bcp, TransactionType.Spend, 19_345L)),
        )
        val loansFlow = MutableStateFlow<List<PersonBalance>>(emptyList())
        every { loanRepository.balancesByPerson() } returns loansFlow
        viewModel = accountsViewModel()
        advanceUntilIdle()

        assertEquals("−S/\u00A0193.45", rowFor(bcp).net)

        loansFlow.value = listOf(personBalance(remaining = Money(999_999_999L)))
        advanceUntilIdle()

        assertEquals("−S/\u00A0193.45", rowFor(bcp).net)
        assertEquals("S/\u00A0193.45", viewModel.state.value.monthSpent)
        assertEquals("+S/\u00A09,999,999.99", viewModel.state.value.loans.totalOwed)
    }

    @Test
    fun `a refused rename closes its dialog and says why once, as a refused delete does`() = runTest {
        coEvery { updateAccount(any(), any()) } throws
            DomainException.ValidationError("Name cannot be empty", ValidationCode.NameRequired)
        val dialogs: MutableList<Pair<Account?, String>> = mutableListOf()
        val effects: MutableList<AccountsEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.map { it.pendingEdit to it.editName }.distinctUntilChanged().collect { dialogs += it }
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effect.collect { effects += it }
        }

        viewModel.onIntent(AccountsIntent.OnEditClick(bcp))
        viewModel.onIntent(AccountsIntent.OnEditNameChange("   "))
        viewModel.onIntent(AccountsIntent.OnEditConfirm)
        advanceUntilIdle()

        assertEquals(listOf(null to "", bcp to "BCP", bcp to "   ", null to ""), dialogs)
        assertEquals(listOf<AccountsEffect>(AccountsEffect.ShowMessage("El nombre no puede estar vacío")), effects)
    }

    @Test
    fun `the month is not loaded until both of its reads end`() = runTest {
        val ended: Flow<List<Nothing>> = flowOf(emptyList())
        val pairsWithOneUnfinished: List<Pair<Flow<List<Nothing>>, Flow<List<Nothing>>>> =
            listOf(unfinishedRead() to ended, ended to unfinishedRead())

        pairsWithOneUnfinished.forEach { (accounts: Flow<List<Nothing>>, movements: Flow<List<Nothing>>) ->
            every { accountRepository.all() } returns accounts
            every { transactionRepository.allInRange(any(), any()) } returns movements
            viewModel = accountsViewModel()
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isLoaded)
            assertFalse(viewModel.state.value.hasReadFailed)
        }
    }

    @Test
    fun `the month is not loaded when either of its reads fails`() = runTest {
        val ended: Flow<List<Nothing>> = flowOf(emptyList())
        val pairsWithOneFailed: List<Pair<Flow<List<Nothing>>, Flow<List<Nothing>>>> =
            listOf(failedRead() to ended, ended to failedRead())

        pairsWithOneFailed.forEach { (accounts: Flow<List<Nothing>>, movements: Flow<List<Nothing>>) ->
            every { accountRepository.all() } returns accounts
            every { transactionRepository.allInRange(any(), any()) } returns movements
            viewModel = accountsViewModel()
            val effects: List<AccountsEffect> = recordEffects()
            advanceUntilIdle()

            assertEquals(listOf<AccountsEffect>(AccountsEffect.ShowMessage("No pudimos leer tu data")), effects)
            assertFalse(viewModel.state.value.isLoaded)
            assertTrue(viewModel.state.value.hasReadFailed)
        }
    }

    @Test
    fun `a ledger read as empty is loaded`() = runTest {
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isLoaded)
        assertTrue(viewModel.state.value.loans.isLoaded)
    }

    @Test
    fun `the total owed is not loaded until its read ends`() = runTest {
        every { loanRepository.balancesByPerson() } returns unfinishedRead()
        viewModel = accountsViewModel()

        advanceUntilIdle()

        assertFalse(viewModel.state.value.loans.isLoaded)
    }

    @Test
    fun `a failed read of the loans leaves only the total owed unloaded`() = runTest {
        every { loanRepository.balancesByPerson() } returns failedRead()
        viewModel = accountsViewModel()
        val effects: List<AccountsEffect> = recordEffects()

        advanceUntilIdle()

        assertEquals(listOf<AccountsEffect>(AccountsEffect.ShowMessage("No pudimos leer tu data")), effects)
        assertFalse(viewModel.state.value.loans.isLoaded)
        assertTrue(viewModel.state.value.isLoaded)
    }

    @Test
    fun `a failed read of the accounts leaves the total owed loaded`() = runTest {
        every { accountRepository.all() } returns failedRead()
        viewModel = accountsViewModel()

        advanceUntilIdle()

        assertTrue(viewModel.state.value.loans.isLoaded)
    }

    @Test
    fun `a read that fails after one that succeeded keeps the page as it was`() = runTest {
        every { accountRepository.all() } returns readThatFailsAfter(listOf(bcp))
        every { transactionRepository.allInRange(any(), any()) } returns flowOf(
            listOf(movement("t-1", bcp, TransactionType.Spend, 19_345L)),
        )
        every { loanRepository.balancesByPerson() } returns readThatFailsAfter(listOf(personBalance()))
        viewModel = accountsViewModel()
        val states: List<AccountsUiState> = recordStates()
        val effects: List<AccountsEffect> = recordEffects()

        advanceUntilIdle()

        val lastState: AccountsUiState = states.last()
        assertEquals(2, effects.size)
        assertTrue(lastState.isLoaded)
        assertEquals(listOf(bcp), lastState.accounts.map { it.account })
        assertEquals("S/\u00A0193.45", lastState.monthSpent)
        assertTrue(lastState.loans.isLoaded)
        assertEquals("+S/\u00A0100.00", lastState.loans.totalOwed)
    }

    @Test
    fun `a new month that cannot be read keeps the last one under its own name`() = runTest {
        val august: YearMonth = YearMonth(2026, Month.AUGUST)
        every { accountRepository.all() } returns flowOf(listOf(bcp))
        every { transactionRepository.allInRange(any(), any()) } returns failedRead()
        every {
            transactionRepository.allInRange(august.startInclusiveDay(), august.endExclusiveDay())
        } returns flowOf(listOf(movement("t-1", bcp, TransactionType.Spend, 19_345L)))
        viewModel = accountsViewModel()
        val states: List<AccountsUiState> = recordStates()
        val effects: List<AccountsEffect> = recordEffects()
        advanceUntilIdle()

        today.value = LocalDate(2026, 9, 1)
        advanceUntilIdle()

        val loadedFigures: Set<Pair<YearMonth, String>> =
            states.filter { it.isLoaded }.map { it.month to it.monthSpent }.toSet()
        assertEquals(listOf<AccountsEffect>(AccountsEffect.ShowMessage("No pudimos leer tu data")), effects)
        assertEquals(setOf(august to "S/\u00A0193.45"), loadedFigures)
    }

    private fun TestScope.recordStates(): List<AccountsUiState> {
        val states: MutableList<AccountsUiState> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect { states += it } }
        return states
    }

    private fun TestScope.recordEffects(): List<AccountsEffect> {
        val effects: MutableList<AccountsEffect> = mutableListOf()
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
