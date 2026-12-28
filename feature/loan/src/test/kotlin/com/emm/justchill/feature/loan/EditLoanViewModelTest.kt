package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.Loan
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

class EditLoanViewModelTest {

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
        every { byId(LoanId("loan-1")) } answers { flowOf(storedLoan) }
    }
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
    private val totalRefusal: String = "El nuevo total es menor de lo que ya se pagó"

    private fun viewModel(loanId: String = "loan-1") = EditLoanViewModel(
        loanId = loanId,
        loanRepository = loanRepository,
        updateLoan = updateLoan,
        todayFlow = FakeTodayFlow(todayDates),
        clock = fixedClock,
        zone = lima,
    )

    @Test
    fun `today is TodayFlow's day, not the clock's`() = runTest {
        val christmas = LocalDate(2026, Month.DECEMBER, 25)
        todayDates.value = christmas

        val vm: EditLoanViewModel = viewModel()
        advanceUntilIdle()

        assertEquals(christmas, vm.state.value.today)
    }

    @Test
    fun `a form left open past midnight opens the date sheet on the new today`() = runTest {
        val vm: EditLoanViewModel = viewModel()
        val todays: MutableList<LocalDate> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { it.today }.distinctUntilChanged().collect { todays += it }
        }
        advanceUntilIdle()
        val nextDay: LocalDate = LocalDate(2026, Month.AUGUST, 11)

        todayDates.value = nextDay
        vm.onIntent(EditLoanIntent.OnSheetRequested(LoanFormSheet.Date))
        advanceUntilIdle()

        assertEquals(listOf(today, nextDay), todays)
    }

    @Test
    fun `a save without a person says so in Spanish`() = runTest {
        val error = DomainException.ValidationError("Person is required", ValidationCode.PersonRequired)
        coEvery { updateLoan(any(), any()) } throws error
        val vm: EditLoanViewModel = viewModel()
        val effects: MutableList<EditLoanEffect> = mutableListOf<EditLoanEffect>()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(EditLoanIntent.Save)
        advanceUntilIdle()

        val showError: EditLoanEffect.ShowError? =
            effects.filterIsInstance<EditLoanEffect.ShowError>().firstOrNull()
        checkNotNull(showError) { "Expected ShowError effect but got: $effects" }
        assertEquals(error.toUserMessage(), showError.message)
        assertEquals("Escribe el nombre de la persona", showError.message)
        assertFalse(showError.message.contains("required"), "must not leak the English diagnostic message")
        job.cancel()
    }

    @Test
    fun `an interest above the ceiling refuses under the interest field, with no effect`() = runTest {
        coEvery { updateLoan(any(), any()) } throws interestOutOfRange
        val vm: EditLoanViewModel = viewModel()
        val effects: MutableList<EditLoanEffect> = mutableListOf()
        val savingFlags: MutableList<Boolean> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect { effects += it } }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { it.isSaving }.distinctUntilChanged().collect { savingFlags += it }
        }
        advanceUntilIdle()

        vm.onIntent(EditLoanIntent.OnPersonNameChange("Ana"))
        vm.onIntent(EditLoanIntent.OnAmountChange("150000"))
        vm.onIntent(EditLoanIntent.OnInterestPercentChange("150"))
        vm.onIntent(EditLoanIntent.Save)
        advanceUntilIdle()

        assertEquals(interestRefusal, vm.state.value.interestError)
        assertNull(vm.state.value.amountError)
        assertEquals(emptyList(), effects)
        assertEquals(listOf(false, true, false), savingFlags)
    }

    @Test
    fun `an edited total below what was paid refuses under the amount field, with no effect`() = runTest {
        coEvery { updateLoan(LoanId("loan-1"), any()) } throws totalBelowPaid
        val vm: EditLoanViewModel = viewModel(loanId = "loan-1")
        val effects: MutableList<EditLoanEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect { effects += it } }
        advanceUntilIdle()

        vm.onIntent(EditLoanIntent.OnAmountChange("1000"))
        vm.onIntent(EditLoanIntent.Save)
        advanceUntilIdle()

        assertEquals(totalRefusal, vm.state.value.amountError)
        assertNull(vm.state.value.interestError)
        assertEquals(emptyList(), effects)
        assertFalse(vm.state.value.isSaving)
    }

    @Test
    fun `a keystroke in the interest field clears its refusal`() = runTest {
        coEvery { updateLoan(any(), any()) } throws interestOutOfRange
        val vm: EditLoanViewModel = viewModel()
        val interestErrors: MutableList<String?> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { it.interestError }.distinctUntilChanged().collect { interestErrors += it }
        }
        advanceUntilIdle()

        vm.onIntent(EditLoanIntent.OnInterestPercentChange("150"))
        vm.onIntent(EditLoanIntent.Save)
        advanceUntilIdle()
        vm.onIntent(EditLoanIntent.OnInterestPercentChange("15"))
        advanceUntilIdle()

        assertEquals(listOf(null, interestRefusal, null), interestErrors)
    }

    @Test
    fun `a keystroke in the amount or the interest field clears the total refusal`() = runTest {
        coEvery { updateLoan(LoanId("loan-1"), any()) } throws totalBelowPaid
        val vm: EditLoanViewModel = viewModel(loanId = "loan-1")
        val amountErrors: MutableList<String?> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { it.amountError }.distinctUntilChanged().collect { amountErrors += it }
        }
        advanceUntilIdle()

        vm.onIntent(EditLoanIntent.Save)
        advanceUntilIdle()
        vm.onIntent(EditLoanIntent.OnAmountChange("1000"))
        advanceUntilIdle()
        vm.onIntent(EditLoanIntent.Save)
        advanceUntilIdle()
        vm.onIntent(EditLoanIntent.OnInterestPercentChange("5"))
        advanceUntilIdle()

        assertEquals(listOf(null, totalRefusal, null, totalRefusal, null), amountErrors)
    }

    @Test
    fun `a database failure on save stays an effect and refuses neither field`() = runTest {
        coEvery { updateLoan(any(), any()) } throws DomainException.DatabaseError(
            IllegalStateException("disk I/O error"),
        )
        val vm: EditLoanViewModel = viewModel()
        val effects: MutableList<EditLoanEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect { effects += it } }
        advanceUntilIdle()

        vm.onIntent(EditLoanIntent.Save)
        advanceUntilIdle()

        assertEquals(
            listOf<EditLoanEffect>(EditLoanEffect.ShowError("Hubo un problema guardando tu data")),
            effects,
        )
        assertNull(vm.state.value.amountError)
        assertNull(vm.state.value.interestError)
        assertFalse(vm.state.value.isSaving)
    }

    @Test
    fun `an edit of a loan that is no longer stored can be saved again`() = runTest {
        coEvery { updateLoan(any(), any()) } throws DomainException.NotFound("Loan")
        val vm: EditLoanViewModel = viewModel(loanId = "loan-1")
        advanceUntilIdle()

        vm.onIntent(EditLoanIntent.Save)
        advanceUntilIdle()
        vm.onIntent(EditLoanIntent.Save)
        advanceUntilIdle()

        coVerify(exactly = 2) { updateLoan(LoanId("loan-1"), any()) }
    }

    @Test
    fun `two quick taps on save write once`() = runTest {
        val gate = CompletableDeferred<Unit>()
        coEvery { updateLoan(any(), any()) } coAnswers { gate.await() }
        val vm: EditLoanViewModel = viewModel()

        vm.onIntent(EditLoanIntent.Save)
        vm.onIntent(EditLoanIntent.Save)
        advanceUntilIdle()

        coVerify(exactly = 1) { updateLoan(any(), any()) }
        gate.complete(Unit)
    }

    @Test
    fun `a save writes the loan the form was opened for`() = runTest {
        val vm: EditLoanViewModel = viewModel(loanId = "loan-1")
        advanceUntilIdle()

        vm.onIntent(EditLoanIntent.Save)
        advanceUntilIdle()

        coVerify(exactly = 1) { updateLoan(LoanId("loan-1"), any()) }
    }

    @Test
    fun `loadLoan seeds every field from the loaded loan`() = runTest {
        val vm: EditLoanViewModel = viewModel(loanId = "loan-1")
        advanceUntilIdle()

        val state: EditLoanUiState = vm.state.value
        assertEquals("Ana", state.personName)
        assertEquals(moneyCentsString(storedLoan.principal), state.amountDigits)
        assertEquals("7.50", state.interestPercentText)
        assertEquals(marchDay, state.date)
        assertEquals("Prestado en efectivo", state.note)
    }

    @Test
    fun `a loanId whose loan no longer exists emits NavigateBack instead of an empty edit form`() = runTest {
        every { loanRepository.byId(LoanId("loan-gone")) } returns flowOf(null)
        val vm: EditLoanViewModel = viewModel(loanId = "loan-gone")
        val effects: MutableList<EditLoanEffect> = mutableListOf<EditLoanEffect>()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }
        advanceUntilIdle()

        assertEquals(listOf<EditLoanEffect>(EditLoanEffect.NavigateBack), effects)
        job.cancel()
    }

    @Test
    fun `an interest-only edit preserves the loaded lentAt time-of-day`() = runTest {
        val vm: EditLoanViewModel = viewModel(loanId = "loan-1")
        advanceUntilIdle()

        vm.onIntent(EditLoanIntent.OnInterestPercentChange("15"))
        vm.onIntent(EditLoanIntent.Save)
        advanceUntilIdle()

        val update: CapturingSlot<LoanUpdate> = slot<LoanUpdate>()
        coVerify { updateLoan(LoanId("loan-1"), capture(update)) }
        assertEquals(lentAtOffTheClockHour, update.captured.lentAt)
    }

    @Test
    fun `OnSheetRequested opens the requested sheet and OnSheetDismissed closes it`() = runTest {
        val vm: EditLoanViewModel = viewModel()
        advanceUntilIdle()
        assertNull(vm.state.value.openSheet)

        vm.onIntent(EditLoanIntent.OnSheetRequested(LoanFormSheet.Amount))
        advanceUntilIdle()
        assertEquals(LoanFormSheet.Amount, vm.state.value.openSheet)

        vm.onIntent(EditLoanIntent.OnSheetDismissed)
        advanceUntilIdle()
        assertNull(vm.state.value.openSheet)
    }

    @Test
    fun `a date pick leaves the date sheet open until the sheet dismisses itself`() = runTest {
        val vm: EditLoanViewModel = viewModel()
        val sheets: MutableList<LoanFormSheet?> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { it.openSheet }.distinctUntilChanged().collect { sheets += it }
        }
        advanceUntilIdle()
        val pickedDay: LocalDate = LocalDate(2026, Month.AUGUST, 3)

        vm.onIntent(EditLoanIntent.OnSheetRequested(LoanFormSheet.Date))
        vm.onIntent(EditLoanIntent.OnDateSelected(pickedDay))
        advanceUntilIdle()

        assertEquals(listOf(null, LoanFormSheet.Date), sheets)
        assertEquals(pickedDay, vm.state.value.date)

        vm.onIntent(EditLoanIntent.OnSheetDismissed)
        advanceUntilIdle()

        assertEquals(listOf(null, LoanFormSheet.Date, null), sheets)
    }
}
