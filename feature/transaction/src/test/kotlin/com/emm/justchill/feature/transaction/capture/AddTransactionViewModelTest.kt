package com.emm.justchill.feature.transaction.capture

import androidx.lifecycle.ViewModelStore
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.CreateTransactionUseCase
import com.emm.justchill.core.domain.transaction.FrequentCombo
import com.emm.justchill.core.domain.transaction.GetFrequentCombosUseCase
import com.emm.justchill.core.domain.transaction.GetTopUsedCategoryIdsUseCase
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.testing.MainDispatcherRule
import io.mockk.CapturingSlot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class AddTransactionViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val lima: TimeZone = TimeZoneContext.System.get("America/Lima")
    private val today: LocalDate = LocalDate(2026, Month.AUGUST, 10)
    private val tomorrow: LocalDate = LocalDate(2026, Month.AUGUST, 11)
    private val augustSaved: YearMonth = YearMonth(2026, Month.AUGUST)

    private class MovableClock(var instant: Instant) : Clock {
        override fun now(): Instant = instant
    }

    private fun instantAt(date: LocalDate, hour: Int, minute: Int): Instant = Instant.fromEpochMilliseconds(
        LocalDateTime(date, LocalTime(hour, minute))
            .toInstant(lima, TransitionHandler.USE_OFFSET_BEFORE)
            .toEpochMilliseconds(),
    )

    private val fixedClock = MovableClock(instantAt(today, hour = 14, minute = 30))
    private val todayDates: MutableStateFlow<LocalDate> = MutableStateFlow(today)

    private fun moveClockAndTodayInto(date: LocalDate, hour: Int, minute: Int) {
        fixedClock.instant = instantAt(date, hour, minute)
        todayDates.value = date
    }

    private val account1 = Account(AccountId("yape"), "Yape")
    private val account2 = Account(AccountId("bcp"), "BCP")

    private val category1 = Category(
        categoryId = CategoryId("food"),
        name = "Comida",
        icon = "food",
        color = "blue",
        categoryType = CategoryType.Spend,
    )
    private val category2 = Category(
        categoryId = CategoryId("salary"),
        name = "Sueldo",
        icon = "money",
        color = "green",
        categoryType = CategoryType.Income,
    )

    private val defaultIncomeCategory = Category(
        categoryId = CategoryId("bonus"),
        name = "Bono",
        icon = "gift",
        color = "purple",
        categoryType = CategoryType.Income,
    )

    private val accountRepository: AccountRepository = mockk {
        every { all() } returns flowOf(listOf(account1, account2), listOf(account1, account2))
    }

    private val categoryRepository: CategoryRepository = mockk {
        every { all() } returns flowOf(
            listOf(category1, defaultIncomeCategory, category2),
            listOf(category1, defaultIncomeCategory, category2),
        )
    }

    private val createTransaction: CreateTransactionUseCase = mockk(relaxed = true)
    private val getTopUsedCategoryIds: GetTopUsedCategoryIdsUseCase = getTopUsedCategoryIdsWithNoHistory()
    private val getFrequentCombos: GetFrequentCombosUseCase = getFrequentCombosWithNoHistory()
    private val transactionStatsRepository: TransactionStatsRepository = transactionStatsWithNoLastUsedAccount()

    private fun buildViewModel(): AddTransactionViewModel = addTransactionViewModel(
        todayDates = todayDates,
        clock = fixedClock,
        zone = lima,
        accountRepository = accountRepository,
        categoryRepository = categoryRepository,
        createTransaction = createTransaction,
        getTopUsedCategoryIds = getTopUsedCategoryIds,
        getFrequentCombos = getFrequentCombos,
        transactionStatsRepository = transactionStatsRepository,
    )

    @Test
    fun `date starts unset and reads as Hoy`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        assertNull(vm.state.value.date)
        assertEquals(today, vm.state.value.today)
        assertEquals("Hoy", vm.state.value.dateLabel)
    }

    @Test
    fun `initial state defaults transactionType to Spend`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals(TransactionType.Spend, vm.state.value.transactionType)
    }

    @Test
    fun `an untouched date saves as the day it is saved on, not the day the screen opened`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        moveClockAndTodayInto(tomorrow, hour = 0, minute = 5)

        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnSave)
        advanceUntilIdle()

        val insert: CapturingSlot<TransactionInsert> = slot()
        coVerify { createTransaction.invoke(capture(insert)) }
        assertEquals(LocalDateTime(tomorrow, LocalTime(0, 5)), insert.captured.occurredAt)
    }

    @Test
    fun `a picked date is not re-resolved when the clock rolls over`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        val picked = LocalDate(2026, Month.JUNE, 13)
        vm.onIntent(AddTransactionIntent.OnDateSelected(picked))
        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        advanceUntilIdle()

        moveClockAndTodayInto(tomorrow, hour = 0, minute = 5)

        vm.onIntent(AddTransactionIntent.OnSave)
        advanceUntilIdle()

        val insert: CapturingSlot<TransactionInsert> = slot()
        coVerify { createTransaction.invoke(capture(insert)) }
        assertEquals(LocalDateTime(picked, LocalTime(0, 5)), insert.captured.occurredAt)
    }

    @Test
    fun `today is TodayFlow's day, not the clock's`() = runTest(testDispatcher) {
        val christmas = LocalDate(2026, Month.DECEMBER, 25)
        todayDates.value = christmas

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals(christmas, vm.state.value.today)
    }

    @Test
    fun `an interaction re-reads the day from TodayFlow, not from the clock`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        assertEquals(today, vm.state.value.today)

        todayDates.value = tomorrow
        vm.onIntent(AddTransactionIntent.OnAmountChange("1"))
        advanceUntilIdle()

        assertEquals(tomorrow, vm.state.value.today)
    }

    @Test
    fun `an untouched date is saved as TodayFlow's day, at the clock's hour`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        todayDates.value = tomorrow
        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnSave)
        advanceUntilIdle()

        val insert: CapturingSlot<TransactionInsert> = slot()
        coVerify { createTransaction.invoke(capture(insert)) }
        assertEquals(LocalDateTime(tomorrow, LocalTime(14, 30)), insert.captured.occurredAt)
    }

    @Test
    fun `today catches up on the next interaction after midnight`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        assertEquals(today, vm.state.value.today)

        moveClockAndTodayInto(tomorrow, hour = 0, minute = 5)
        vm.onIntent(AddTransactionIntent.OnAmountChange("1"))
        advanceUntilIdle()

        assertEquals(tomorrow, vm.state.value.today)
    }

    @Test
    fun `a date picked yesterday reads as Ayer once the day rolls over`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(AddTransactionIntent.OnDateSelected(today))
        advanceUntilIdle()
        assertEquals("Hoy", vm.state.value.dateLabel)

        moveClockAndTodayInto(tomorrow, hour = 0, minute = 5)
        vm.onIntent(AddTransactionIntent.OnAmountChange("1"))
        advanceUntilIdle()

        assertEquals("Ayer", vm.state.value.dateLabel)
    }

    @Test
    fun `OnDateSelected replaces the day in the state`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(AddTransactionIntent.OnDateSelected(LocalDate(2026, Month.JUNE, 13)))
        advanceUntilIdle()

        assertEquals(LocalDate(2026, Month.JUNE, 13), vm.state.value.date)
        assertEquals("13 jun", vm.state.value.dateLabel)
    }

    @Test
    fun `save sends the picked day with the hour it was recorded at`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        val picked = LocalDate(2026, Month.JUNE, 13)
        vm.onIntent(AddTransactionIntent.OnDateSelected(picked))
        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        advanceUntilIdle()

        vm.onIntent(AddTransactionIntent.OnSave)
        advanceUntilIdle()

        val insert: CapturingSlot<TransactionInsert> = slot()
        coVerify { createTransaction.invoke(capture(insert)) }
        assertEquals(LocalDateTime(picked, LocalTime(14, 30)), insert.captured.occurredAt)
    }

    @Test
    fun `a save keeps the CTA saving until the pad leaves, so a second OnSave writes nothing`() =
        runTest(testDispatcher) {
            val vm: AddTransactionViewModel = buildViewModel()
            advanceUntilIdle()

            vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
            vm.onIntent(AddTransactionIntent.OnSave)
            advanceUntilIdle()
            vm.onIntent(AddTransactionIntent.OnSave)
            advanceUntilIdle()

            coVerify(exactly = 1) { createTransaction.invoke(any()) }
            assertTrue(vm.state.value.isSaving, "a lowered saving flag lets a double tap write the movement twice")
        }

    @Test
    fun `a failed save frees the CTA for another try`() = runTest(testDispatcher) {
        coEvery { createTransaction.invoke(any()) } throws DomainException.Busy("database locked")
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        vm.onIntent(AddTransactionIntent.OnSave)
        advanceUntilIdle()

        assertFalse(vm.state.value.isSaving, "a saving flag left raised after a failure locks the CTA for good")
    }

    @Test
    fun `a save emits exactly one Saved effect`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        val effects: MutableList<AddTransactionEffect> = mutableListOf()
        val collector: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        vm.onIntent(AddTransactionIntent.OnSave)
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnSave)
        advanceUntilIdle()
        collector.cancel()

        assertEquals(listOf<AddTransactionEffect>(AddTransactionEffect.TransactionSaved(augustSaved)), effects)
    }

    @Test
    fun `a save with no date picked lands on TodayFlow's month`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        val effects: MutableList<AddTransactionEffect> = mutableListOf()
        val collector: Job = launch { vm.effect.collect { effects.add(it) } }

        todayDates.value = LocalDate(2026, Month.SEPTEMBER, 1)
        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        vm.onIntent(AddTransactionIntent.OnSave)
        advanceUntilIdle()
        collector.cancel()

        assertEquals(
            listOf<AddTransactionEffect>(AddTransactionEffect.TransactionSaved(YearMonth(2026, Month.SEPTEMBER))),
            effects,
        )
    }

    @Test
    fun `a save with a June date picked lands on June`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        val effects: MutableList<AddTransactionEffect> = mutableListOf()
        val collector: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AddTransactionIntent.OnDateSelected(LocalDate(2026, Month.JUNE, 13)))
        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        vm.onIntent(AddTransactionIntent.OnSave)
        advanceUntilIdle()
        collector.cancel()

        assertEquals(
            listOf<AddTransactionEffect>(AddTransactionEffect.TransactionSaved(YearMonth(2026, Month.JUNE))),
            effects,
        )
    }

    @Test
    fun `a resume after a completed save re-sends the exit with the saved month`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        val effects: MutableList<AddTransactionEffect> = mutableListOf()
        val collector: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AddTransactionIntent.OnDateSelected(LocalDate(2026, Month.JUNE, 13)))
        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        vm.onIntent(AddTransactionIntent.OnSave)
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnResumed)
        advanceUntilIdle()
        collector.cancel()

        val saved = AddTransactionEffect.TransactionSaved(YearMonth(2026, Month.JUNE))
        assertEquals(listOf<AddTransactionEffect>(saved, saved), effects)
        coVerify(exactly = 1) { createTransaction.invoke(any()) }
    }

    @Test
    fun `a resume before any save sends nothing`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        val effects: MutableList<AddTransactionEffect> = mutableListOf()
        val collector: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        vm.onIntent(AddTransactionIntent.OnResumed)
        advanceUntilIdle()
        collector.cancel()

        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a resume while the write is still running sends nothing`() = runTest(testDispatcher) {
        val gate: CompletableDeferred<TransactionId> = CompletableDeferred()
        coEvery { createTransaction.invoke(any()) } coAnswers { gate.await() }
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        val effects: MutableList<AddTransactionEffect> = mutableListOf()
        val collector: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        vm.onIntent(AddTransactionIntent.OnSave)
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnResumed)
        advanceUntilIdle()
        val beforeTheWriteReturns: List<AddTransactionEffect> = effects.toList()
        gate.complete(TransactionId("tx-1"))
        advanceUntilIdle()
        collector.cancel()

        assertEquals(emptyList(), beforeTheWriteReturns)
        assertEquals(listOf<AddTransactionEffect>(AddTransactionEffect.TransactionSaved(augustSaved)), effects)
    }

    @Test
    fun `a resume after a failed save sends nothing`() = runTest(testDispatcher) {
        coEvery { createTransaction.invoke(any()) } throws DomainException.Busy("database locked")
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        val effects: MutableList<AddTransactionEffect> = mutableListOf()
        val collector: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        vm.onIntent(AddTransactionIntent.OnSave)
        advanceUntilIdle()
        val afterTheFailure: List<AddTransactionEffect> = effects.toList()
        vm.onIntent(AddTransactionIntent.OnResumed)
        advanceUntilIdle()
        collector.cancel()

        assertTrue(afterTheFailure.single() is AddTransactionEffect.ShowError)
        assertEquals(afterTheFailure, effects)
    }

    @Test
    fun `a second OnSave sent before the write resolves does not call createTransaction again`() =
        runTest(testDispatcher) {
            val gate: CompletableDeferred<TransactionId> = CompletableDeferred()
            coEvery { createTransaction.invoke(any()) } coAnswers { gate.await() }

            val vm: AddTransactionViewModel = buildViewModel()
            advanceUntilIdle()

            vm.onIntent(AddTransactionIntent.OnSave)
            vm.onIntent(AddTransactionIntent.OnSave)
            advanceUntilIdle()

            gate.complete(TransactionId("tx-1"))
            advanceUntilIdle()

            coVerify(exactly = 1) { createTransaction.invoke(any()) }
        }

    @Test
    fun `the top ranked combo preselects the account on init`() = runTest(testDispatcher) {
        val combo = FrequentCombo(AccountId("bcp"), CategoryId("food"), TransactionType.Spend)
        coEvery { getFrequentCombos.invoke(TransactionType.Spend, any<Int>(), any<Int>()) } returns listOf(combo)

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals("bcp", vm.state.value.accountSelected?.accountId?.value)
        assertEquals("food", vm.state.value.categorySelected?.categoryId?.value)
    }

    @Test
    fun `a type switch preselects from the new type's top ranked combo`() = runTest(testDispatcher) {
        val spendCombo = FrequentCombo(AccountId("yape"), CategoryId("food"), TransactionType.Spend)
        val incomeCombo = FrequentCombo(AccountId("bcp"), CategoryId("salary"), TransactionType.Income)
        coEvery { getFrequentCombos.invoke(TransactionType.Spend, any<Int>(), any<Int>()) } returns listOf(spendCombo)
        coEvery { getFrequentCombos.invoke(TransactionType.Income, any<Int>(), any<Int>()) } returns listOf(incomeCombo)

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(AddTransactionIntent.OnTransactionTypeChange(TransactionType.Income))
        advanceUntilIdle()

        assertEquals("bcp", vm.state.value.accountSelected?.accountId?.value)
        assertEquals("salary", vm.state.value.categorySelected?.categoryId?.value)
        coVerify(atLeast = 1) { getFrequentCombos.invoke(TransactionType.Income, any<Int>(), any<Int>()) }
    }

    @Test
    fun `accountSelected is last-used account on init when history exists`() = runTest(testDispatcher) {
        coEvery { transactionStatsRepository.lastUsedAccountId() } returns AccountId("bcp")

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals("bcp", vm.state.value.accountSelected?.accountId?.value)
    }

    @Test
    fun `no account is offered while the last-used one is still loading`() = runTest(testDispatcher) {
        val lastUsedAccountId = CompletableDeferred<AccountId?>()
        coEvery { transactionStatsRepository.lastUsedAccountId() } coAnswers { lastUsedAccountId.await() }

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        assertNull(vm.state.value.accountSelected)

        lastUsedAccountId.complete(AccountId("bcp"))
        advanceUntilIdle()
        assertEquals("bcp", vm.state.value.accountSelected?.accountId?.value)
    }

    @Test
    fun `accountSelected falls back to firstOrNull when no history`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals("yape", vm.state.value.accountSelected?.accountId?.value)
    }

    @Test
    fun `accountSelected falls back to firstOrNull when last-used account was deleted`() = runTest(testDispatcher) {
        coEvery { transactionStatsRepository.lastUsedAccountId() } returns AccountId("deleted-account")

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals("yape", vm.state.value.accountSelected?.accountId?.value)
    }

    @Test
    fun `accountSelected is null when account list is empty`() = runTest(testDispatcher) {
        every { accountRepository.all() } returns flowOf(emptyList())

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        assertNull(vm.state.value.accountSelected)
    }

    @Test
    fun `a category created from a Spend movement joins the Spend list`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        val created = SelectableCategory(
            categoryId = CategoryId("subscriptions"),
            name = "Suscripciones",
            iconId = "card",
            categoryType = CategoryType.Spend,
            colorId = "blue",
        )

        vm.onIntent(AddTransactionIntent.OnNewValueFromOthers(created))
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(TransactionType.Spend, state.transactionType)
        assertEquals(created, state.categorySelected)
        assertEquals(created, state.categories.first(), "the new one is offered first")
        assertTrue(
            state.categories.all { it.categoryType == CategoryType.Spend },
            "a Spend movement must not be offered Income categories: ${'$'}{state.categories}",
        )
    }

    @Test
    fun `a category of the other type is not attached to the movement`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        val before = vm.state.value
        val incomeCategory = SelectableCategory(
            categoryId = CategoryId("salary"),
            name = "Sueldo",
            iconId = "money",
            categoryType = CategoryType.Income,
            colorId = "green",
        )

        vm.onIntent(AddTransactionIntent.OnNewValueFromOthers(incomeCategory))
        advanceUntilIdle()

        assertEquals(before.categorySelected, vm.state.value.categorySelected)
        assertTrue(vm.state.value.categories.all { it.categoryType == CategoryType.Spend })
    }

    @Test
    fun `OnPreselectCombo resolves once data arrives when sent before it loads`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        vm.onIntent(
            AddTransactionIntent.OnPreselectCombo(
                accountId = "bcp",
                categoryId = "salary",
                type = TransactionType.Income,
            ),
        )
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(TransactionType.Income, state.transactionType)
        assertEquals("bcp", state.accountSelected?.accountId?.value)
        assertEquals("salary", state.categorySelected?.categoryId?.value)
    }

    @Test
    fun `OnPreselectCombo resolves immediately when data is already loaded`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(
            AddTransactionIntent.OnPreselectCombo(
                accountId = "bcp",
                categoryId = "salary",
                type = TransactionType.Income,
            ),
        )
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(TransactionType.Income, state.transactionType)
        assertEquals("bcp", state.accountSelected?.accountId?.value)
        assertEquals("salary", state.categorySelected?.categoryId?.value)
    }

    @Test
    fun `OnPreselectCombo with a missing id keeps the ordinary defaults`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        val defaultAccountId = vm.state.value.accountSelected?.accountId?.value

        vm.onIntent(
            AddTransactionIntent.OnPreselectCombo(
                accountId = "deleted-account",
                categoryId = "deleted-category",
                type = TransactionType.Income,
            ),
        )
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(
            TransactionType.Income,
            state.transactionType,
            "the type still switches even when the ids do not resolve",
        )
        assertEquals(defaultAccountId, state.accountSelected?.accountId?.value)
        assertEquals(defaultIncomeCategory.categoryId.value, state.categorySelected?.categoryId?.value)
    }

    @Test
    fun `OnPreselectCombo with every field null touches nothing`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        val before = vm.state.value

        vm.onIntent(AddTransactionIntent.OnPreselectCombo(accountId = null, categoryId = null, type = null))
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(before.accountSelected, state.accountSelected)
        assertEquals(before.categorySelected, state.categorySelected)
        assertEquals(before.transactionType, state.transactionType)
    }

    @Test
    fun `a repeat OnPreselectCombo does not re-apply and clobber the user's own edit`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        val request = AddTransactionIntent.OnPreselectCombo(
            accountId = "bcp",
            categoryId = "salary",
            type = TransactionType.Income,
        )

        vm.onIntent(request)
        advanceUntilIdle()

        vm.onIntent(AddTransactionIntent.OnAccountSelected(account1))
        vm.onIntent(request)
        advanceUntilIdle()

        assertEquals("yape", vm.state.value.accountSelected?.accountId?.value)
    }

    @Test
    fun `a preselected id lands as soon as a later catalog emission carries it`() = runTest(testDispatcher) {
        val accounts: MutableStateFlow<List<Account>> = MutableStateFlow(listOf(account1))
        every { accountRepository.all() } returns accounts

        val vm: AddTransactionViewModel = buildViewModel()
        vm.onIntent(AddTransactionIntent.OnPreselectCombo(accountId = "bcp", categoryId = null, type = null))
        advanceUntilIdle()
        assertEquals("yape", vm.state.value.accountSelected?.accountId?.value)

        accounts.value = listOf(account1, account2)
        advanceUntilIdle()

        assertEquals("bcp", vm.state.value.accountSelected?.accountId?.value)
    }

    @Test
    fun `the empty-account CTA condition stays false until the catalog answers`() = runTest(testDispatcher) {
        every { accountRepository.all() } returns flowOf(emptyList())

        val vm: AddTransactionViewModel = buildViewModel()
        assertFalse(vm.state.value.hasNoAccounts, "the empty-state CTA must not flash before the catalog answers")

        advanceUntilIdle()

        assertTrue(vm.state.value.hasNoAccounts)
    }

    @Test
    fun `a category picked under Spend survives a round trip through Income`() = runTest(testDispatcher) {
        val otherSpendCategory = Category(
            categoryId = CategoryId("transport"),
            name = "Transporte",
            icon = "bus",
            color = "red",
            categoryType = CategoryType.Spend,
        )
        every { categoryRepository.all() } returns flowOf(
            listOf(category1, otherSpendCategory, defaultIncomeCategory, category2),
        )

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        val picked = vm.state.value.categories.first { it.categoryId == otherSpendCategory.categoryId }
        vm.onIntent(AddTransactionIntent.OnCategorySelected(picked))
        vm.onIntent(AddTransactionIntent.OnTransactionTypeChange(TransactionType.Income))
        advanceUntilIdle()
        assertEquals(defaultIncomeCategory.categoryId.value, vm.state.value.categorySelected?.categoryId?.value)

        vm.onIntent(AddTransactionIntent.OnTransactionTypeChange(TransactionType.Spend))
        advanceUntilIdle()

        assertEquals("transport", vm.state.value.categorySelected?.categoryId?.value)
    }

    @Test
    fun `a preselect whose category id is dangling still lands the account id that resolves`() =
        runTest(testDispatcher) {
            val vm: AddTransactionViewModel = buildViewModel()

            vm.onIntent(
                AddTransactionIntent.OnPreselectCombo(
                    accountId = "bcp",
                    categoryId = "deleted-category",
                    type = TransactionType.Income,
                ),
            )
            advanceUntilIdle()

            val state = vm.state.value
            assertEquals("bcp", state.accountSelected?.accountId?.value)
            assertEquals(defaultIncomeCategory.categoryId.value, state.categorySelected?.categoryId?.value)
        }

    @Test
    fun `a type switch never preselects from the previous type's combos`() = runTest(testDispatcher) {
        val spendCombo = FrequentCombo(AccountId("bcp"), CategoryId("food"), TransactionType.Spend)
        coEvery { getFrequentCombos.invoke(TransactionType.Spend, any<Int>(), any<Int>()) } returns listOf(spendCombo)
        coEvery {
            getTopUsedCategoryIds.invoke(TransactionType.Spend, any<Int>(), any<Int>())
        } returns listOf(CategoryId("food"))
        val incomeReads = CompletableDeferred<Unit>()
        coEvery { getTopUsedCategoryIds.invoke(TransactionType.Income, any<Int>(), any<Int>()) } coAnswers {
            incomeReads.await()
            emptyList()
        }

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        assertEquals("bcp", vm.state.value.accountSelected?.accountId?.value)
        assertEquals(listOf("food"), vm.state.value.frequentCategoryIds)

        vm.onIntent(AddTransactionIntent.OnTransactionTypeChange(TransactionType.Income))
        advanceUntilIdle()

        assertEquals(
            "yape",
            vm.state.value.accountSelected?.accountId?.value,
            "a Spend combo cannot preselect an Income movement",
        )
        assertTrue(vm.state.value.frequentCategoryIds.isEmpty())

        incomeReads.complete(Unit)
        advanceUntilIdle()
    }

    @Test
    fun `a cleared screen stops init instead of running on past the cancelled last-used read`() =
        runTest(testDispatcher) {
            var accountsRead = false
            every { accountRepository.all() } answers {
                accountsRead = true
                flowOf(listOf(account1, account2))
            }
            var lastUsedReadReached = false
            coEvery { transactionStatsRepository.lastUsedAccountId() } coAnswers {
                lastUsedReadReached = true
                awaitCancellation()
            }
            val store = ViewModelStore()

            val vm: AddTransactionViewModel = buildViewModel()
            store.put("addTransaction", vm)
            runCurrent()
            store.clear()
            advanceUntilIdle()

            assertTrue(lastUsedReadReached)
            assertFalse(accountsRead)
        }

    @Test
    fun `a type switch after a preselect keeps the account and never offers the other type's category`() =
        runTest(testDispatcher) {
            val vm: AddTransactionViewModel = buildViewModel()
            vm.onIntent(
                AddTransactionIntent.OnPreselectCombo(
                    accountId = "bcp",
                    categoryId = "salary",
                    type = TransactionType.Income,
                ),
            )
            vm.onIntent(AddTransactionIntent.OnTransactionTypeChange(TransactionType.Spend))
            advanceUntilIdle()

            val state = vm.state.value
            assertEquals(TransactionType.Spend, state.transactionType)
            assertEquals("bcp", state.accountSelected?.accountId?.value)
            assertEquals(category1.categoryId.value, state.categorySelected?.categoryId?.value)
        }

    @Test
    fun `the note keeps its focus in the state until it is left`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(AddTransactionIntent.OnNoteFocusChange(isFocused = true))
        assertTrue(vm.state.value.isNoteFocused)

        vm.onIntent(AddTransactionIntent.OnNoteFocusChange(isFocused = false))
        assertFalse(vm.state.value.isNoteFocused)
    }

    @Test
    fun `OnSheetRequested opens the requested sheet and OnSheetDismissed closes it`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        assertNull(vm.state.value.openSheet)

        vm.onIntent(AddTransactionIntent.OnSheetRequested(TransactionSheet.Account))
        advanceUntilIdle()
        assertEquals(TransactionSheet.Account, vm.state.value.openSheet)

        vm.onIntent(AddTransactionIntent.OnSheetDismissed)
        advanceUntilIdle()
        assertNull(vm.state.value.openSheet)
    }

    @Test
    fun `the typed amount reaches the ranking use case`() = runTest(testDispatcher) {
        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(AddTransactionIntent.OnAmountChange("5000"))
        advanceUntilIdle()

        coVerify(exactly = 1) {
            getFrequentCombos.invoke(TransactionType.Spend, any<Int>(), any<Int>(), Money(5000L))
        }
    }

    @Test
    fun `the ranked first combo supplies the account and the category defaults`() = runTest(testDispatcher) {
        coEvery { transactionStatsRepository.lastUsedAccountId() } returns AccountId("yape")
        val ranked = FrequentCombo(AccountId("bcp"), CategoryId("food"), TransactionType.Spend)
        coEvery {
            getFrequentCombos.invoke(TransactionType.Spend, any<Int>(), any<Int>(), Money(5000L))
        } returns listOf(ranked)

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnAmountChange("5000"))
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals("bcp", state.accountSelected?.accountId?.value, "the ranking outranks the last-used account")
        assertEquals("food", state.categorySelected?.categoryId?.value)
    }

    @Test
    fun `a re-rank never overwrites the account the user picked`() = runTest(testDispatcher) {
        val smallAmountCombo = FrequentCombo(AccountId("bcp"), CategoryId("food"), TransactionType.Spend)
        val largeAmountCombo = FrequentCombo(AccountId("yape"), CategoryId("food"), TransactionType.Spend)
        coEvery {
            getFrequentCombos.invoke(TransactionType.Spend, any<Int>(), any<Int>(), Money(500L))
        } returns listOf(smallAmountCombo)
        coEvery {
            getFrequentCombos.invoke(TransactionType.Spend, any<Int>(), any<Int>(), Money(50000L))
        } returns listOf(largeAmountCombo)

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnAmountChange("500"))
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnAccountSelected(account2))
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnAmountChange("50000"))
        advanceUntilIdle()

        assertEquals("bcp", vm.state.value.accountSelected?.accountId?.value)
    }

    @Test
    fun `a re-rank never overwrites the category the user picked`() = runTest(testDispatcher) {
        val transport = Category(
            categoryId = CategoryId("transport"),
            name = "Transporte",
            icon = "bus",
            color = "red",
            categoryType = CategoryType.Spend,
        )
        every { categoryRepository.all() } returns flowOf(
            listOf(category1, transport, defaultIncomeCategory, category2),
        )
        val largeAmountCombo = FrequentCombo(AccountId("yape"), CategoryId("food"), TransactionType.Spend)
        coEvery {
            getFrequentCombos.invoke(TransactionType.Spend, any<Int>(), any<Int>(), Money(50000L))
        } returns listOf(largeAmountCombo)

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnAmountChange("500"))
        advanceUntilIdle()
        val picked: SelectableCategory = vm.state.value.categories.first { it.categoryId == transport.categoryId }
        vm.onIntent(AddTransactionIntent.OnCategorySelected(picked))
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnAmountChange("50000"))
        advanceUntilIdle()

        assertEquals("transport", vm.state.value.categorySelected?.categoryId?.value)
    }

    @Test
    fun `the first digit typed reaches the ranking use case`() = runTest(testDispatcher) {
        val queried: MutableList<Money?> = recordedComboQueries()

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnAmountChange("1"))
        advanceUntilIdle()

        assertEquals(listOf(null, Money(1L)), queried)
    }

    @Test
    fun `an empty pad ranks without waiting out the debounce`() = runTest(testDispatcher) {
        val queried: MutableList<Money?> = recordedComboQueries()

        buildViewModel()
        runCurrent()

        assertEquals(listOf<Money?>(null), queried, "the screen opens on an answer, not on a timer")
    }

    @Test
    fun `digits typed inside the debounce window issue one query, for the last amount`() = runTest(testDispatcher) {
        val queried: MutableList<Money?> = recordedComboQueries()

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnAmountChange("5"))
        advanceTimeBy(RERANK_DEBOUNCE_MILLIS / 3)
        vm.onIntent(AddTransactionIntent.OnAmountChange("50"))
        advanceTimeBy(RERANK_DEBOUNCE_MILLIS / 3)
        vm.onIntent(AddTransactionIntent.OnAmountChange("500"))
        advanceUntilIdle()

        assertEquals(listOf(null, Money(500L)), queried, "three digits typed in one burst rank once, on the last one")
    }

    @Test
    fun `a pause between digits issues the next query`() = runTest(testDispatcher) {
        val queried: MutableList<Money?> = recordedComboQueries()

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnAmountChange("5"))
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnAmountChange("50"))
        advanceUntilIdle()

        assertEquals(listOf(null, Money(5L), Money(50L)), queried)
    }

    @Test
    fun `a type switch re-ranks without waiting for the amount's debounce`() = runTest(testDispatcher) {
        val queried = mutableListOf<Pair<TransactionType, Money?>>()
        coEvery {
            getFrequentCombos.invoke(any<TransactionType>(), any<Int>(), any<Int>(), any())
        } coAnswers {
            queried += arg<TransactionType>(0) to arg<Money?>(3)
            emptyList()
        }

        val vm: AddTransactionViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnAmountChange("500"))
        advanceUntilIdle()
        vm.onIntent(AddTransactionIntent.OnTransactionTypeChange(TransactionType.Income))
        runCurrent()

        assertEquals(TransactionType.Income to Money(500L), queried.last())
    }

    @Test
    fun `the preselection keeps the settled combo while the next amount's ranking is in flight`() =
        runTest(testDispatcher) {
            val typeOnlyCombo = FrequentCombo(AccountId("bcp"), CategoryId("food"), TransactionType.Spend)
            val rankedCombo = FrequentCombo(AccountId("yape"), CategoryId("food"), TransactionType.Spend)
            coEvery {
                getFrequentCombos.invoke(TransactionType.Spend, any<Int>(), any<Int>())
            } returns listOf(typeOnlyCombo)
            val rankedReads = CompletableDeferred<Unit>()
            coEvery {
                getFrequentCombos.invoke(TransactionType.Spend, any<Int>(), any<Int>(), Money(50000L))
            } coAnswers {
                rankedReads.await()
                listOf(rankedCombo)
            }

            val vm: AddTransactionViewModel = buildViewModel()
            advanceUntilIdle()
            assertEquals("bcp", vm.state.value.accountSelected?.accountId?.value)

            vm.onIntent(AddTransactionIntent.OnAmountChange("50000"))
            advanceUntilIdle()

            assertEquals(
                "bcp",
                vm.state.value.accountSelected?.accountId?.value,
                "the pad answers with the last ranking it has until the next one lands, never with a blank",
            )

            rankedReads.complete(Unit)
            advanceUntilIdle()

            assertEquals("yape", vm.state.value.accountSelected?.accountId?.value)
        }

    @Test
    fun `a preselected combo survives the re-rank a typed amount triggers`() = runTest(testDispatcher) {
        val ranked = FrequentCombo(AccountId("yape"), CategoryId("food"), TransactionType.Spend)
        coEvery {
            getFrequentCombos.invoke(TransactionType.Spend, any<Int>(), any<Int>(), Money(50000L))
        } returns listOf(ranked)

        val vm: AddTransactionViewModel = buildViewModel()
        vm.onIntent(
            AddTransactionIntent.OnPreselectCombo(
                accountId = "bcp",
                categoryId = "food",
                type = TransactionType.Spend,
            ),
        )
        advanceUntilIdle()

        vm.onIntent(AddTransactionIntent.OnAmountChange("50000"))
        advanceUntilIdle()

        assertEquals("bcp", vm.state.value.accountSelected?.accountId?.value)
        assertTrue(vm.state.value.preselectConsumed)
    }

    private fun recordedComboQueries(): MutableList<Money?> {
        val queried = mutableListOf<Money?>()
        coEvery {
            getFrequentCombos.invoke(any<TransactionType>(), any<Int>(), any<Int>(), any())
        } coAnswers {
            queried += arg<Money?>(3)
            emptyList()
        }
        return queried
    }
}
