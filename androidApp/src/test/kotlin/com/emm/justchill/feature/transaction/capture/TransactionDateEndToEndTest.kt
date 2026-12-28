package com.emm.justchill.feature.transaction.capture

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.category.CategoryUsageLocalDataSource
import com.emm.justchill.core.database.category.DefaultCategoryUsageRepository
import com.emm.justchill.core.database.transaction.DefaultTransactionRepository
import com.emm.justchill.core.database.transaction.TransactionLocalDataSource
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.CreateAccountUseCase
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.GetCategoryOrderUseCase
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.CreateTransactionUseCase
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import com.emm.justchill.core.domain.transaction.UpdateTransactionUseCase
import com.emm.justchill.core.inMemorySqliteDriver
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.NoOpDiagnosticsLogger
import com.emm.justchill.feature.transaction.edit.EditTransactionEffect
import com.emm.justchill.feature.transaction.edit.EditTransactionIntent
import com.emm.justchill.feature.transaction.edit.EditTransactionPage
import com.emm.justchill.feature.transaction.edit.EditTransactionViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.job
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Clock
import kotlin.time.Instant

class TransactionDateEndToEndTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: JustChillDatabase
    private lateinit var transactionRepository: TransactionRepository

    private val liveViewModels: MutableList<ViewModel> = mutableListOf()

    private val lima: TimeZone = TimeZoneContext.System.get("America/Lima")

    private class MovableClock(var instant: Instant) : Clock {
        override fun now(): Instant = instant
    }

    private fun instantAt(date: LocalDate, hour: Int, minute: Int): Instant =
        LocalDateTime(date, LocalTime(hour, minute)).toInstant(lima, TransitionHandler.USE_OFFSET_BEFORE)

    private val today = LocalDate(2026, Month.AUGUST, 10)
    private val clock = MovableClock(instantAt(today, hour = 14, minute = 30))

    private val account = Account(AccountId("acc-1"), "BCP")
    private val accountRepository = mockk<AccountRepository> {
        every { all() } returns flowOf(listOf(account))
        coEvery { find(account.accountId) } returns account
    }
    private val categoryRepository = mockk<CategoryRepository> { every { all() } returns flowOf(emptyList()) }

    @Before
    fun setUp() {
        driver = inMemorySqliteDriver()
        JustChillDatabase.Schema.create(driver)
        db = JustChillDatabase(driver)
        driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        driver.execute(
            null,
            "INSERT INTO accounts(accountId, name, type, currency, updatedAt, createdAt) " +
                "VALUES ('acc-1', 'BCP', 'Bank', 'PEN', 1, 1)",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO categories(categoryId, name, icon, color, categoryType, updatedAt, createdAt) " +
                "VALUES ('food', 'Comida', 'food', 'orange', 'Spend', 1, 1)",
            0,
        )
        transactionRepository = DefaultTransactionRepository(
            TransactionLocalDataSource(LedgerDatabase(db, Dispatchers.Unconfined), clock),
        )
    }

    @After
    fun tearDown() {
        try {
            check(liveViewModels.isEmpty()) { "A ViewModel outlived its test" }
        } finally {
            driver.close()
        }
    }

    private fun endToEndTest(body: suspend TestScope.() -> Unit): TestResult = runTest(testDispatcher) {
        try {
            body()
        } finally {
            stopViewModelsWhileMainAndTheDriverAreAlive()
        }
    }

    private suspend fun stopViewModelsWhileMainAndTheDriverAreAlive() {
        liveViewModels.forEach { viewModel -> viewModel.viewModelScope.cancel() }
        liveViewModels.forEach { viewModel -> viewModel.viewModelScope.coroutineContext.job.join() }
        liveViewModels.clear()
    }

    @Test
    fun `the day the user picked is the day the column holds`() = endToEndTest {
        val vm = addViewModel().awaitReady()

        vm.onIntent(AddTransactionIntent.OnDateSelected(LocalDate(2026, Month.JUNE, 13)))
        vm.save85Soles()
        assertEquals(YearMonth(2026, Month.JUNE), vm.savedMonth())

        assertEquals("2026-06-13T14:30:00", storedOccurredAt("tx-1"))
    }

    @Test
    fun `a transaction saved just after midnight is booked on the new day`() = endToEndTest {
        val vm = addViewModel().awaitReady()

        clock.instant = instantAt(LocalDate(2026, Month.AUGUST, 11), hour = 0, minute = 5)
        vm.save85Soles()
        assertEquals(YearMonth(2026, Month.AUGUST), vm.savedMonth())

        assertEquals("2026-08-11T00:05:00", storedOccurredAt("tx-1"))
    }

    @Test
    fun `editing only the amount leaves the stored date byte-for-byte identical`() = endToEndTest {
        val stored = seedTransaction("2026-03-04T09:15:33")

        val vm = editViewModel().awaitLoaded()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(9_999L)))
        vm.onIntent(EditTransactionIntent.SaveClicked)
        assertEquals(EditTransactionEffect.MovementSaved, vm.effect.first())

        assertEquals(stored, storedOccurredAt("tx-edit"))
        assertEquals(9_999L, db.transactionsQueries.find("tx-edit").executeAsOne().amount)
    }

    @Test
    fun `an evening transaction survives an amount-only edit without moving a day`() = endToEndTest {
        val stored = seedTransaction("2026-03-04T23:30:00")

        val vm = editViewModel().awaitLoaded()
        vm.onIntent(EditTransactionIntent.AmountTyped(Money(9_999L)))
        vm.onIntent(EditTransactionIntent.SaveClicked)
        assertEquals(EditTransactionEffect.MovementSaved, vm.effect.first())

        assertEquals(stored, storedOccurredAt("tx-edit"))
    }

    @Test
    fun `moving a transaction to another day keeps the hour it was recorded at`() = endToEndTest {
        seedTransaction("2026-03-04T09:15:33")

        val vm = editViewModel().awaitLoaded()
        vm.onIntent(EditTransactionIntent.DayPicked(LocalDate(2026, Month.JUNE, 13)))
        vm.onIntent(EditTransactionIntent.SaveClicked)
        assertEquals(EditTransactionEffect.MovementSaved, vm.effect.first())

        assertEquals("2026-06-13T09:15:33", storedOccurredAt("tx-edit"))
    }

    @Test
    fun `re-saving the same transaction never drifts`() = endToEndTest {
        seedTransaction("2026-03-04T23:30:00")

        (1L..5L).forEach { cents: Long ->
            val vm = editViewModel().awaitLoaded()
            vm.onIntent(EditTransactionIntent.AmountTyped(Money(cents)))
            vm.onIntent(EditTransactionIntent.SaveClicked)
            assertEquals(EditTransactionEffect.MovementSaved, vm.effect.first())
        }

        assertEquals("2026-03-04T23:30:00", storedOccurredAt("tx-edit"))
    }

    @Test
    fun `the stored date reaches the edit screen unchanged, wherever the device is`() = endToEndTest {
        seedTransaction("2026-03-04T23:30:00")

        val karachi: EditTransactionViewModel =
            editViewModel(zone = TimeZoneContext.System.get("Asia/Karachi")).awaitLoaded()

        assertEquals(LocalDate(2026, Month.MARCH, 4), (karachi.state.value.page as EditTransactionPage.Editing).date)
    }

    private fun AddTransactionViewModel.save85Soles() {
        listOf(8, 5).forEach { digit: Int -> onIntent(AddTransactionIntent.OnKeyPressed(KeypadKey.Digit(digit))) }
        onIntent(AddTransactionIntent.OnCategoryPicked(state.value.categories.single()))
    }

    private suspend fun AddTransactionViewModel.savedMonth(): YearMonth =
        when (val exit: AddTransactionEffect = effect.first()) {
            is AddTransactionEffect.TransactionSaved -> exit.movement.month
        }

    private val movementIds: UniqueIdProvider = object : UniqueIdProvider {
        override val id: String get() = "tx-1"
    }

    private fun addViewModel(): AddTransactionViewModel = AddTransactionViewModel(
        createTransaction = CreateTransactionUseCase(
            transactionRepository = transactionRepository,
            clock = clock,
            zone = lima,
        ),
        createAccount = CreateAccountUseCase(accountRepository, movementIds),
        uniqueIdProvider = movementIds,
        getCategoryOrder = GetCategoryOrderUseCase(
            DefaultCategoryUsageRepository(CategoryUsageLocalDataSource(LedgerDatabase(db, Dispatchers.Unconfined))),
            lima,
        ),
        transactionStatsRepository = mockk<TransactionStatsRepository> {
            coEvery { lastUsedAccountId() } returns null
        },
        accountRepository = accountRepository,
        todayFlow = todayFlowOnTheTestClock(lima),
        clock = clock,
        zone = lima,
        savedState = SavedStateHandle(),
        logger = NoOpDiagnosticsLogger(),
    ).also { viewModel -> liveViewModels += viewModel }

    private fun editViewModel(zone: TimeZone = lima): EditTransactionViewModel = EditTransactionViewModel(
        transactionId = "tx-edit",
        accountRepository = accountRepository,
        categoryRepository = categoryRepository,
        updateTransaction = UpdateTransactionUseCase(transactionRepository, clock, zone),
        transactionRepository = transactionRepository,
        transactionUndoRepository = mockk<TransactionUndoRepository>(),
        todayFlow = todayFlowOnTheTestClock(zone),
    ).also { viewModel -> liveViewModels += viewModel }

    private fun todayFlowOnTheTestClock(zone: TimeZone): TodayFlow = object : TodayFlow {
        override fun today(): LocalDate = clock.now().toLocalDateTime(zone).date

        override fun invoke(): Flow<LocalDate> = flowOf(today())
    }

    private suspend fun AddTransactionViewModel.awaitReady(): AddTransactionViewModel {
        state.first { it.accountSelected != null }
        return this
    }

    private suspend fun EditTransactionViewModel.awaitLoaded(): EditTransactionViewModel {
        state.first { it.page is EditTransactionPage.Editing }
        return this
    }

    private suspend fun seedTransaction(occurredAt: String): String {
        db.transactionsQueries.insert(
            transactionId = "tx-edit",
            type = "Spend",
            amount = 8540L,
            description = "Mercado",
            occurredAt = occurredAt,
            categoryId = null,
            accountId = "acc-1",
            createdAt = 1L,
            updatedAt = 1L,
        )
        assertNotNull(transactionRepository.find(TransactionId("tx-edit")))
        return occurredAt
    }

    private fun storedOccurredAt(id: String): String = db.transactionsQueries.find(id).executeAsOne().occurredAt
}
