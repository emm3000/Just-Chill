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
import com.emm.justchill.core.testing.RecoveringRead
import com.emm.justchill.core.testing.failedRead
import com.emm.justchill.core.testing.readThatFailsAfter
import com.emm.justchill.core.testing.unfinishedRead
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.atTime
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val ATTEMPTS_PER_READ: Int = 4
private const val WRITE_FAILURE: String = "Hubo un problema guardando tu data"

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

            assertEquals(listOf<AccountsEffect>(AccountsEffect.ShowReadError("No pudimos leer tu data")), effects)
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

        assertEquals(listOf<AccountsEffect>(AccountsEffect.ShowReadError("No pudimos leer tu data")), effects)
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
        assertEquals(listOf<AccountsEffect>(AccountsEffect.ShowReadError("No pudimos leer tu data")), effects)
        assertEquals(setOf(august to "S/\u00A0193.45"), loadedFigures)
    }

    @Test
    fun `returning after a failed read of the month reads it again`() = runTest {
        val accounts: RecoveringRead<List<Account>> = RecoveringRead(listOf(bcp))
        every { accountRepository.all() } returns accounts.read()
        viewModel = accountsViewModel()
        val states: List<AccountsUiState> = recordStates()
        advanceUntilIdle()

        accounts.isReadable = true
        leaveAndReturn()

        assertEquals(
            listOf(false to false, true to false, false to true),
            states.map { it.hasReadFailed to it.isLoaded }.withoutRepeats(),
        )
        assertEquals(listOf(bcp), states.last().accounts.map { it.account })
    }

    @Test
    fun `returning after a failed read of the loans reads them again`() = runTest {
        val balances: RecoveringRead<List<PersonBalance>> = RecoveringRead(listOf(personBalance()))
        every { loanRepository.balancesByPerson() } returns balances.read()
        viewModel = accountsViewModel()
        val states: List<AccountsUiState> = recordStates()
        advanceUntilIdle()

        balances.isReadable = true
        leaveAndReturn()

        assertEquals(
            listOf(false to false, true to false, false to true),
            states.map { it.loans.hasReadFailed to it.loans.isLoaded }.withoutRepeats(),
        )
        assertEquals("+S/\u00A0100.00", states.last().loans.totalOwed)
    }

    @Test
    fun `returning reads again only the part that failed`() = runTest {
        val accounts: RecoveringRead<List<Account>> = RecoveringRead(listOf(bcp))
        val balances: RecoveringRead<List<PersonBalance>> = RecoveringRead(listOf(personBalance()))
        accounts.isReadable = true
        every { accountRepository.all() } returns accounts.read()
        every { loanRepository.balancesByPerson() } returns balances.read()
        viewModel = accountsViewModel()
        advanceUntilIdle()
        val attemptsBeforeLeaving: Int = accounts.attempts

        balances.isReadable = true
        leaveAndReturn()

        assertEquals(attemptsBeforeLeaving, accounts.attempts)
        assertTrue(viewModel.state.value.loans.isLoaded)
    }

    @Test
    fun `returning after a read that succeeded changes nothing on the page`() = runTest {
        val accounts: RecoveringRead<List<Account>> = RecoveringRead(listOf(bcp))
        val balances: RecoveringRead<List<PersonBalance>> = RecoveringRead(listOf(personBalance()))
        accounts.isReadable = true
        balances.isReadable = true
        every { accountRepository.all() } returns accounts.read()
        every { loanRepository.balancesByPerson() } returns balances.read()
        viewModel = accountsViewModel()
        val states: List<AccountsUiState> = recordStates()
        advanceUntilIdle()
        val statesBeforeLeaving: List<AccountsUiState> = states.toList()
        val attemptsBeforeLeaving: List<Int> = listOf(accounts.attempts, balances.attempts)

        leaveAndReturn()

        assertTrue(statesBeforeLeaving.last().isLoaded)
        assertEquals(statesBeforeLeaving, states)
        assertEquals(attemptsBeforeLeaving, listOf(accounts.attempts, balances.attempts))
    }

    @Test
    fun `a second failure on return says so once more`() = runTest {
        every { accountRepository.all() } returns failedRead()
        viewModel = accountsViewModel()
        val effects: List<AccountsEffect> = recordEffects()
        advanceUntilIdle()

        leaveAndReturn()

        val unreadable: AccountsEffect = AccountsEffect.ShowReadError("No pudimos leer tu data")
        assertEquals(listOf(unreadable, unreadable), effects)
        assertTrue(viewModel.state.value.isUnreadable)
    }

    @Test
    fun `returning again while a read is being retried starts no second one`() = runTest {
        val accounts: RecoveringRead<List<Account>> = RecoveringRead(listOf(bcp))
        every { accountRepository.all() } returns accounts.read()
        viewModel = accountsViewModel()
        advanceUntilIdle()
        val attemptsBeforeLeaving: Int = accounts.attempts

        repeat(2) {
            viewModel.onIntent(AccountsIntent.ScreenVisibilityChanged(isShown = false))
            viewModel.onIntent(AccountsIntent.ScreenVisibilityChanged(isShown = true))
            runCurrent()
        }
        advanceUntilIdle()

        assertEquals(ATTEMPTS_PER_READ, accounts.attempts - attemptsBeforeLeaving)
    }

    @Test
    fun `a read that fails while the tab is hidden leaves no message for the return`() = runTest {
        val accounts: RecoveringRead<List<Account>> = RecoveringRead(listOf(bcp))
        every { accountRepository.all() } returns accounts.read()
        viewModel = accountsViewModel()
        val effects: List<AccountsEffect> = recordEffects()
        viewModel.onIntent(AccountsIntent.ScreenVisibilityChanged(isShown = false))
        advanceUntilIdle()
        assertTrue(viewModel.state.value.hasReadFailed)

        accounts.isReadable = true
        viewModel.onIntent(AccountsIntent.ScreenVisibilityChanged(isShown = true))
        advanceUntilIdle()

        assertEquals(emptyList(), effects)
        assertTrue(viewModel.state.value.isLoaded)
    }

    private fun <T> List<T>.withoutRepeats(): List<T> =
        filterIndexed { index: Int, value: T -> index == 0 || value != this[index - 1] }

    private fun TestScope.leaveAndReturn() {
        viewModel.onIntent(AccountsIntent.ScreenVisibilityChanged(isShown = false))
        advanceUntilIdle()
        viewModel.onIntent(AccountsIntent.ScreenVisibilityChanged(isShown = true))
        advanceUntilIdle()
    }

    private fun TestScope.recordStates(): List<AccountsUiState> {
        val states: MutableList<AccountsUiState> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect { states += it } }
        return states
    }

    private fun TestScope.recordEffects(
        viewModel: AccountsViewModel = this@AccountsViewModelTest.viewModel,
    ): List<AccountsEffect> {
        val effects: MutableList<AccountsEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effect.collect { effects += it } }
        return effects
    }

    private fun TestScope.openRename(typedName: String): AccountsViewModel {
        advanceUntilIdle()
        viewModel.onIntent(AccountsIntent.OnEditClick(bcp))
        viewModel.onIntent(AccountsIntent.OnEditNameChange(typedName))
        return viewModel
    }

    private fun TestScope.confirmRename(viewModel: AccountsViewModel) {
        viewModel.onIntent(AccountsIntent.OnEditConfirm)
        advanceUntilIdle()
    }

    private fun failedWrite(): DomainException = DomainException.DatabaseError(IllegalStateException("disk full"))

    @Test
    fun `a rename that fails keeps the typed name`() = runTest {
        coEvery { updateAccount(any(), any()) } throws failedWrite()
        val viewModel: AccountsViewModel = openRename(typedName = "Ahorros")

        confirmRename(viewModel)

        assertEquals("Ahorros", viewModel.state.value.edit?.name)
    }

    @Test
    fun `a rename that fails says why in its dialog`() = runTest {
        coEvery { updateAccount(any(), any()) } throws failedWrite()
        val viewModel: AccountsViewModel = openRename(typedName = "Ahorros")

        confirmRename(viewModel)

        assertEquals(WRITE_FAILURE, viewModel.state.value.edit?.failureMessage)
    }

    @Test
    fun `a failure told in the dialog is not told again on the page behind it`() = runTest {
        coEvery { updateAccount(any(), any()) } throws failedWrite()
        val viewModel: AccountsViewModel = openRename(typedName = "Ahorros")
        val effects: List<AccountsEffect> = recordEffects(viewModel)

        confirmRename(viewModel)

        assertEquals(WRITE_FAILURE, viewModel.state.value.edit?.failureMessage)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a blank name is refused in the dialog`() = runTest {
        coEvery { updateAccount(any(), any()) } throws
            DomainException.ValidationError("Name cannot be empty", ValidationCode.NameRequired)
        val viewModel: AccountsViewModel = openRename(typedName = "   ")

        confirmRename(viewModel)

        assertEquals("El nombre no puede estar vacío", viewModel.state.value.edit?.failureMessage)
        assertEquals("   ", viewModel.state.value.edit?.name)
    }

    @Test
    fun `a new try takes the last failure out of the dialog`() = runTest {
        coEvery { updateAccount(any(), any()) } throws failedWrite()
        val viewModel: AccountsViewModel = openRename(typedName = "Ahorros")
        confirmRename(viewModel)
        assertEquals(1, viewModel.state.value.edit?.failureCount)
        coEvery { updateAccount(any(), any()) } coAnswers { awaitCancellation() }

        confirmRename(viewModel)

        val editInFlight: AccountEditUi = checkNotNull(viewModel.state.value.edit)
        assertTrue(editInFlight.isSaving)
        assertNull(editInFlight.failureMessage)
    }

    @Test
    fun `typing takes the last failure out of the dialog`() = runTest {
        coEvery { updateAccount(any(), any()) } throws failedWrite()
        val viewModel: AccountsViewModel = openRename(typedName = "Ahorros")
        confirmRename(viewModel)
        assertEquals(1, viewModel.state.value.edit?.failureCount)

        viewModel.onIntent(AccountsIntent.OnEditNameChange("Ahorro"))

        assertNull(checkNotNull(viewModel.state.value.edit).failureMessage)
    }

    @Test
    fun `a rename that failed can be saved on the next try`() = runTest {
        coEvery { updateAccount(any(), any()) } throws failedWrite()
        val viewModel: AccountsViewModel = openRename(typedName = "Ahorros")
        confirmRename(viewModel)
        coEvery { updateAccount(any(), any()) } returns Unit

        confirmRename(viewModel)

        coVerify(exactly = 2) { updateAccount(bcp.accountId, any()) }
        assertNull(viewModel.state.value.edit)
    }

    @Test
    fun `failing twice in the same words is two failures`() = runTest {
        coEvery { updateAccount(any(), any()) } throws failedWrite()
        val viewModel: AccountsViewModel = openRename(typedName = "Ahorros")

        confirmRename(viewModel)
        confirmRename(viewModel)

        assertEquals(WRITE_FAILURE, viewModel.state.value.edit?.failureMessage)
        assertEquals(2, viewModel.state.value.edit?.failureCount)
    }

    @Test
    fun `a second tap while saving does not save twice`() = runTest {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        coEvery { updateAccount(any(), any()) } coAnswers { gate.await() }
        val viewModel: AccountsViewModel = openRename(typedName = "Ahorros")

        repeat(2) { viewModel.onIntent(AccountsIntent.OnEditConfirm) }
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        coVerify(exactly = 1) { updateAccount(bcp.accountId, any()) }
    }

    @Test
    fun `a rename that works closes its dialog`() = runTest {
        coEvery { updateAccount(any(), any()) } returns Unit
        val viewModel: AccountsViewModel = openRename(typedName = "Ahorros")
        assertEquals("Ahorros", viewModel.state.value.edit?.name)

        confirmRename(viewModel)

        assertNull(viewModel.state.value.edit)
    }

    @Test
    fun `a dismissal while saving waits for the save to say how it ended`() = runTest {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        coEvery { updateAccount(any(), any()) } coAnswers { gate.await() }
        val viewModel: AccountsViewModel = openRename(typedName = "Ahorros")
        confirmRename(viewModel)

        viewModel.onIntent(AccountsIntent.OnEditDismiss)
        gate.completeExceptionally(failedWrite())
        advanceUntilIdle()

        assertEquals("Ahorros", viewModel.state.value.edit?.name)
        assertEquals(WRITE_FAILURE, viewModel.state.value.edit?.failureMessage)
    }

    @Test
    fun `a read that fails under the edit dialog waits for the dialog to close`() = runTest {
        val viewModel: AccountsViewModel = openRenameWhoseReadFails()
        val effects: List<AccountsEffect> = recordEffects(viewModel)

        advanceUntilIdle()

        assertTrue(viewModel.state.value.hasReadFailed)
        assertNull(checkNotNull(viewModel.state.value.edit).failureMessage)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a read that failed under the edit dialog is told on the page once the rename is saved`() = runTest {
        coEvery { updateAccount(any(), any()) } returns Unit
        val viewModel: AccountsViewModel = openRenameWhoseReadFails()
        val effects: List<AccountsEffect> = recordEffects(viewModel)
        advanceUntilIdle()

        confirmRename(viewModel)

        assertEquals(toldReadFailure, effects)
    }

    @Test
    fun `a failed try does not lose a read that failed under the edit dialog`() = runTest {
        coEvery { updateAccount(any(), any()) } throws failedWrite()
        val viewModel: AccountsViewModel = openRenameWhoseReadFails()
        val effects: List<AccountsEffect> = recordEffects(viewModel)
        advanceUntilIdle()
        confirmRename(viewModel)
        assertEquals(WRITE_FAILURE, viewModel.state.value.edit?.failureMessage)

        viewModel.onIntent(AccountsIntent.OnEditDismiss)
        advanceUntilIdle()

        assertEquals(toldReadFailure, effects)
    }

    @Test
    fun `a read failure told as the edit dialog closed is not told at the next close`() = runTest {
        val viewModel: AccountsViewModel = openRenameWhoseReadFails()
        val effects: List<AccountsEffect> = recordEffects(viewModel)
        advanceUntilIdle()

        repeat(2) {
            viewModel.onIntent(AccountsIntent.OnEditDismiss)
            viewModel.onIntent(AccountsIntent.OnEditClick(bcp))
            advanceUntilIdle()
        }

        assertEquals(toldReadFailure, effects)
    }

    private fun TestScope.openRenameWhoseReadFails(): AccountsViewModel {
        every { accountRepository.all() } returns readThatFailsAfter(listOf(bcp))
        viewModel = accountsViewModel()
        runCurrent()
        viewModel.onIntent(AccountsIntent.OnEditClick(bcp))
        return viewModel
    }

    private val toldReadFailure: List<AccountsEffect> =
        listOf(AccountsEffect.ShowReadError("No pudimos leer tu data"))

    @Test
    fun `two reads that fail under the edit dialog are told once`() = runTest {
        every { loanRepository.balancesByPerson() } returns readThatFailsAfter(listOf(personBalance()))
        val viewModel: AccountsViewModel = openRenameWhoseReadFails()
        val effects: List<AccountsEffect> = recordEffects(viewModel)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.loans.hasReadFailed)

        viewModel.onIntent(AccountsIntent.OnEditDismiss)
        advanceUntilIdle()

        assertEquals(toldReadFailure, effects)
    }

    @Test
    fun `a read failure kept under the edit dialog is dropped when the page is hidden`() = runTest {
        val accounts: RecoveringRead<List<Account>> = RecoveringRead(listOf(bcp))
        every { accountRepository.all() } returns accounts.read()
        viewModel = accountsViewModel()
        val effects: List<AccountsEffect> = recordEffects()
        viewModel.onIntent(AccountsIntent.OnEditClick(bcp))
        advanceUntilIdle()
        assertTrue(viewModel.state.value.hasReadFailed)

        accounts.isReadable = true
        leaveAndReturn()
        viewModel.onIntent(AccountsIntent.OnEditDismiss)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isLoaded)
        assertEquals(emptyList(), effects)
    }
}
