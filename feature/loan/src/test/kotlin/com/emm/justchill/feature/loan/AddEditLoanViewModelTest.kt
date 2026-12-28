package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.LoanUpdate
import com.emm.justchill.core.domain.loan.UpdateLoanUseCase
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.format.moneyCentsString
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import io.mockk.CapturingSlot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
import kotlin.time.Clock
import kotlin.time.Instant

class AddEditLoanViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val lima: TimeZone = TimeZoneContext.System.get("America/Lima")
    private val today = LocalDate(2026, Month.AUGUST, 10)

    private class MovableClock(var instant: Instant) : Clock {
        override fun now(): Instant = instant
    }

    private fun instantAt(date: LocalDate, hour: Int, minute: Int): Instant = Instant.fromEpochMilliseconds(
        LocalDateTime(date, LocalTime(hour, minute))
            .toInstant(lima, TransitionHandler.USE_OFFSET_BEFORE)
            .toEpochMilliseconds(),
    )

    private val fixedClock = MovableClock(instantAt(today, hour = 14, minute = 30))
    private val todayDates = MutableStateFlow(today)

    private val loanRepository = mockk<LoanRepository> {
        every { balancesByPerson() } returns flowOf(emptyList())
    }
    private val createLoan = mockk<CreateLoanUseCase>(relaxed = true)
    private val updateLoan = mockk<UpdateLoanUseCase>(relaxed = true)

    private val marchDay = LocalDate(2026, Month.MARCH, 4)
    private val lentAtOffTheClockHour = LocalDateTime(marchDay, LocalTime(9, 15, 33))

    private val storedLoan = Loan(
        id = LoanId("loan-1"),
        personName = "Ana",
        personKey = "ana",
        principal = Money(150_000L),
        interestBps = 750,
        totalDue = Money(161_250L),
        note = "Prestado en efectivo",
        lentAt = lentAtOffTheClockHour,
    )

    private val interestOutOfRange: DomainException = DomainException.ValidationError(
        "Interest must be between 0 and 10000 bps, got 15000",
        ValidationCode.InterestOutOfRange,
    )
    private val totalBelowPaid: DomainException = DomainException.ValidationError(
        "New total is below what has already been paid",
        ValidationCode.TotalBelowPaid,
    )
    private val interestRefusal: String = "El interés debe estar entre 0% y 100%"
    private val totalRefusal: String = "El nuevo total es menor de lo que ya te pagaron"

    private fun viewModel(loanId: String? = null) = AddEditLoanViewModel(
        loanId = loanId,
        loanRepository = loanRepository,
        createLoan = createLoan,
        updateLoan = updateLoan,
        todayFlow = FakeTodayFlow(todayDates),
        clock = fixedClock,
        zone = lima,
    )

    @Test
    fun `today is TodayFlow's day, not the clock's`() = runTest {
        val christmas = LocalDate(2026, Month.DECEMBER, 25)
        todayDates.value = christmas

        val vm: AddEditLoanViewModel = viewModel()
        advanceUntilIdle()

        assertEquals(christmas, vm.state.value.today)
    }

    @Test
    fun `a form left open past midnight opens the date sheet on the new today`() = runTest {
        val vm: AddEditLoanViewModel = viewModel()
        val todays: MutableList<LocalDate> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { it.today }.distinctUntilChanged().collect { todays += it }
        }
        advanceUntilIdle()
        val nextDay: LocalDate = LocalDate(2026, Month.AUGUST, 11)

        todayDates.value = nextDay
        vm.onIntent(AddEditLoanIntent.OnSheetRequested(LoanFormSheet.Date))
        advanceUntilIdle()

        assertEquals(listOf(today, nextDay), todays)
    }

    @Test
    fun `an untouched date is lent on TodayFlow's day, at the clock's hour`() = runTest {
        coEvery { createLoan(any()) } returns Unit
        val christmas = LocalDate(2026, Month.DECEMBER, 25)
        todayDates.value = christmas
        val vm: AddEditLoanViewModel = viewModel()

        vm.onIntent(AddEditLoanIntent.OnPersonNameChange("Ana"))
        vm.onIntent(AddEditLoanIntent.OnAmountChange("150000"))
        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()

        val insert: CapturingSlot<LoanInsert> = slot<LoanInsert>()
        coVerify { createLoan(capture(insert)) }
        assertEquals(LocalDateTime(christmas, LocalTime(14, 30)), insert.captured.lentAt)
    }

    @Test
    fun `create with CreateLoanUseCase throwing PersonRequired emits ShowError with the Spanish message`() = runTest {
        val error = DomainException.ValidationError("Person is required", ValidationCode.PersonRequired)
        coEvery { createLoan(any()) } throws error
        val vm: AddEditLoanViewModel = viewModel()
        val effects: MutableList<AddEditLoanEffect> = mutableListOf<AddEditLoanEffect>()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()

        val showError: AddEditLoanEffect.ShowError? =
            effects.filterIsInstance<AddEditLoanEffect.ShowError>().firstOrNull()
        checkNotNull(showError) { "Expected ShowError effect but got: $effects" }
        assertEquals(error.toUserMessage(), showError.message)
        assertEquals("Escribe a quién le prestaste", showError.message)
        assertFalse(showError.message.contains("required"), "must not leak the English diagnostic message")
        job.cancel()
    }

    @Test
    fun `an interest above the ceiling refuses under the interest field, with no effect`() = runTest {
        coEvery { createLoan(any()) } throws interestOutOfRange
        val vm: AddEditLoanViewModel = viewModel()
        val effects: MutableList<AddEditLoanEffect> = mutableListOf()
        val savingFlags: MutableList<Boolean> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect { effects += it } }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { it.isSaving }.distinctUntilChanged().collect { savingFlags += it }
        }
        advanceUntilIdle()

        vm.onIntent(AddEditLoanIntent.OnPersonNameChange("Ana"))
        vm.onIntent(AddEditLoanIntent.OnAmountChange("150000"))
        vm.onIntent(AddEditLoanIntent.OnInterestPercentChange("150"))
        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()

        assertEquals(interestRefusal, vm.state.value.interestError)
        assertNull(vm.state.value.amountError)
        assertEquals(emptyList(), effects)
        assertEquals(listOf(false, true, false), savingFlags)
    }

    @Test
    fun `an edited total below what was paid refuses under the amount field, with no effect`() = runTest {
        every { loanRepository.byId(LoanId("loan-1")) } returns flowOf(storedLoan)
        coEvery { updateLoan(LoanId("loan-1"), any()) } throws totalBelowPaid
        val vm: AddEditLoanViewModel = viewModel(loanId = "loan-1")
        val effects: MutableList<AddEditLoanEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect { effects += it } }
        advanceUntilIdle()

        vm.onIntent(AddEditLoanIntent.OnAmountChange("1000"))
        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()

        assertEquals(totalRefusal, vm.state.value.amountError)
        assertNull(vm.state.value.interestError)
        assertEquals(emptyList(), effects)
        assertFalse(vm.state.value.isSaving)
    }

    @Test
    fun `a keystroke in the interest field clears its refusal`() = runTest {
        coEvery { createLoan(any()) } throws interestOutOfRange
        val vm: AddEditLoanViewModel = viewModel()
        val interestErrors: MutableList<String?> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { it.interestError }.distinctUntilChanged().collect { interestErrors += it }
        }
        advanceUntilIdle()

        vm.onIntent(AddEditLoanIntent.OnInterestPercentChange("150"))
        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()
        vm.onIntent(AddEditLoanIntent.OnInterestPercentChange("15"))
        advanceUntilIdle()

        assertEquals(listOf(null, interestRefusal, null), interestErrors)
    }

    @Test
    fun `a keystroke in the amount or the interest field clears the total refusal`() = runTest {
        every { loanRepository.byId(LoanId("loan-1")) } returns flowOf(storedLoan)
        coEvery { updateLoan(LoanId("loan-1"), any()) } throws totalBelowPaid
        val vm: AddEditLoanViewModel = viewModel(loanId = "loan-1")
        val amountErrors: MutableList<String?> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { it.amountError }.distinctUntilChanged().collect { amountErrors += it }
        }
        advanceUntilIdle()

        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()
        vm.onIntent(AddEditLoanIntent.OnAmountChange("1000"))
        advanceUntilIdle()
        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()
        vm.onIntent(AddEditLoanIntent.OnInterestPercentChange("5"))
        advanceUntilIdle()

        assertEquals(listOf(null, totalRefusal, null, totalRefusal, null), amountErrors)
    }

    @Test
    fun `a database failure on save stays an effect and refuses neither field`() = runTest {
        coEvery { createLoan(any()) } throws DomainException.DatabaseError(IllegalStateException("disk I/O error"))
        val vm: AddEditLoanViewModel = viewModel()
        val effects: MutableList<AddEditLoanEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect { effects += it } }
        advanceUntilIdle()

        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()

        assertEquals(
            listOf<AddEditLoanEffect>(AddEditLoanEffect.ShowError("Hubo un problema guardando tu data")),
            effects,
        )
        assertNull(vm.state.value.amountError)
        assertNull(vm.state.value.interestError)
        assertFalse(vm.state.value.isSaving)
    }

    @Test
    fun `an edit of a loan that is no longer stored can be saved again`() = runTest {
        every { loanRepository.byId(LoanId("loan-1")) } returns flowOf(storedLoan)
        coEvery { updateLoan(any(), any()) } throws DomainException.NotFound("Loan")
        val vm: AddEditLoanViewModel = viewModel(loanId = "loan-1")
        advanceUntilIdle()

        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()
        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()

        coVerify(exactly = 2) { updateLoan(LoanId("loan-1"), any()) }
    }

    @Test
    fun `a null loanId calls CreateLoanUseCase and never UpdateLoanUseCase`() = runTest {
        val vm: AddEditLoanViewModel = viewModel(loanId = null)

        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()

        coVerify(exactly = 1) { createLoan(any()) }
        coVerify(exactly = 0) { updateLoan(any(), any()) }
    }

    @Test
    fun `Save dispatched twice before the first resolves calls CreateLoanUseCase once`() = runTest {
        val gate = CompletableDeferred<Unit>()
        coEvery { createLoan(any()) } coAnswers { gate.await() }
        val vm: AddEditLoanViewModel = viewModel()

        vm.onIntent(AddEditLoanIntent.Save)
        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()

        coVerify(exactly = 1) { createLoan(any()) }
        gate.complete(Unit)
    }

    @Test
    fun `a non-null loanId calls UpdateLoanUseCase with that LoanId and never CreateLoanUseCase`() = runTest {
        every { loanRepository.byId(LoanId("loan-1")) } returns flowOf(storedLoan)
        val vm: AddEditLoanViewModel = viewModel(loanId = "loan-1")
        advanceUntilIdle()

        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()

        coVerify(exactly = 1) { updateLoan(LoanId("loan-1"), any()) }
        coVerify(exactly = 0) { createLoan(any()) }
    }

    @Test
    fun `loadLoan seeds every field from the loaded loan`() = runTest {
        every { loanRepository.byId(LoanId("loan-1")) } returns flowOf(storedLoan)
        val vm: AddEditLoanViewModel = viewModel(loanId = "loan-1")
        advanceUntilIdle()

        val state: AddEditLoanUiState = vm.state.value
        assertEquals("Ana", state.personName)
        assertEquals(moneyCentsString(storedLoan.principal), state.amountDigits)
        assertEquals("7.50", state.interestPercentText)
        assertEquals(marchDay, state.date)
        assertEquals("Prestado en efectivo", state.note)
    }

    @Test
    fun `a loanId whose loan no longer exists emits NavigateBack instead of an empty edit form`() = runTest {
        every { loanRepository.byId(LoanId("loan-gone")) } returns flowOf(null)
        val vm: AddEditLoanViewModel = viewModel(loanId = "loan-gone")
        val effects: MutableList<AddEditLoanEffect> = mutableListOf<AddEditLoanEffect>()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }
        advanceUntilIdle()

        assertEquals(listOf<AddEditLoanEffect>(AddEditLoanEffect.NavigateBack), effects)
        job.cancel()
    }

    @Test
    fun `an interest-only edit preserves the loaded lentAt time-of-day`() = runTest {
        every { loanRepository.byId(LoanId("loan-1")) } returns flowOf(storedLoan)
        val vm: AddEditLoanViewModel = viewModel(loanId = "loan-1")
        advanceUntilIdle()

        vm.onIntent(AddEditLoanIntent.OnInterestPercentChange("15"))
        vm.onIntent(AddEditLoanIntent.Save)
        advanceUntilIdle()

        val update: CapturingSlot<LoanUpdate> = slot<LoanUpdate>()
        coVerify { updateLoan(LoanId("loan-1"), capture(update)) }
        assertEquals(lentAtOffTheClockHour, update.captured.lentAt)
    }

    @Test
    fun `OnSheetRequested opens the requested sheet and OnSheetDismissed closes it`() = runTest {
        val vm: AddEditLoanViewModel = viewModel()
        advanceUntilIdle()
        assertNull(vm.state.value.openSheet)

        vm.onIntent(AddEditLoanIntent.OnSheetRequested(LoanFormSheet.Amount))
        advanceUntilIdle()
        assertEquals(LoanFormSheet.Amount, vm.state.value.openSheet)

        vm.onIntent(AddEditLoanIntent.OnSheetDismissed)
        advanceUntilIdle()
        assertNull(vm.state.value.openSheet)
    }

    @Test
    fun `a date pick leaves the date sheet open until the sheet dismisses itself`() = runTest {
        val vm: AddEditLoanViewModel = viewModel()
        val sheets: MutableList<LoanFormSheet?> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { it.openSheet }.distinctUntilChanged().collect { sheets += it }
        }
        advanceUntilIdle()
        val pickedDay: LocalDate = LocalDate(2026, Month.AUGUST, 3)

        vm.onIntent(AddEditLoanIntent.OnSheetRequested(LoanFormSheet.Date))
        vm.onIntent(AddEditLoanIntent.OnDateSelected(pickedDay))
        advanceUntilIdle()

        assertEquals(listOf(null, LoanFormSheet.Date), sheets)
        assertEquals(pickedDay, vm.state.value.date)

        vm.onIntent(AddEditLoanIntent.OnSheetDismissed)
        advanceUntilIdle()

        assertEquals(listOf(null, LoanFormSheet.Date, null), sheets)
    }
}
