package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.DeleteLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentInsert
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanPaymentUpdate
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.loan.RegisterLoanPaymentUseCase
import com.emm.justchill.core.domain.loan.UpdateLoanPaymentUseCase
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.failedRead
import com.emm.justchill.core.testing.readThatFailsAfter
import com.emm.justchill.core.testing.unfinishedRead
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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

class LoanDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val loanRepository = mockk<LoanRepository>()
    private val loanPaymentRepository = mockk<LoanPaymentRepository>()
    private val deleteLoan = mockk<DeleteLoanUseCase>()
    private val registerLoanPayment = mockk<RegisterLoanPaymentUseCase>()
    private val updateLoanPayment = mockk<UpdateLoanPaymentUseCase>()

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

    private val loanIdValue = LoanId("loan-1")

    private val loan = Loan(
        id = loanIdValue,
        personName = "Ana",
        personKey = "ana",
        principal = Money(100_000L),
        interestBps = 1_000,
        totalDue = Money(110_000L),
        note = "Nota del préstamo",
        lentAt = LocalDateTime.parse("2026-08-01T12:00:00"),
    )

    private fun payment(id: String, amount: Long, note: String = "") = LoanPayment(
        id = LoanPaymentId(id),
        loanId = loanIdValue,
        amount = Money(amount),
        method = PaymentMethod.Cash,
        paidAt = LocalDateTime.parse("2026-08-05T09:00:00"),
        note = note,
    )

    private fun viewModel() = LoanDetailViewModel(
        "loan-1",
        loanRepository,
        loanPaymentRepository,
        deleteLoan,
        registerLoanPayment,
        updateLoanPayment,
        FakeTodayFlow(todayDates),
        fixedClock,
        lima,
    )

    @Test
    fun `payments follow byLoan and remaining is derived from their amounts`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(
            listOf(payment("pay-1", amount = 30_000L), payment("pay-2", amount = 20_000L)),
        )

        val vm = viewModel()
        advanceUntilIdle()

        val summary = checkNotNull(vm.state.value.summary)
        assertEquals("Ana", summary.personName)
        assertEquals("S/\u00A0500.00", summary.paidSoFar)
        assertEquals("S/\u00A0600.00", summary.remaining)
        assertEquals(listOf("pay-1", "pay-2"), vm.state.value.payments.map { it.paymentId })
    }

    @Test
    fun `OnEditLoanClick emits NavigateToEditLoan`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())
        val vm = viewModel()
        val effects = mutableListOf<LoanDetailEffect>()
        val job = launch { vm.effect.collect { effects.add(it) } }
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.OnEditLoanClick)
        advanceUntilIdle()

        assertTrue(effects.any { it == LoanDetailEffect.NavigateToEditLoan })
        job.cancel()
    }

    @Test
    fun `OnDeleteLoanConfirm calls DeleteLoanUseCase with the route's loan id and emits LoanDeleted`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())
        coEvery { deleteLoan(any()) } returns Unit
        val vm = viewModel()
        val effects = mutableListOf<LoanDetailEffect>()
        val job = launch { vm.effect.collect { effects.add(it) } }
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.OnDeleteLoanClick)
        vm.onIntent(LoanDetailIntent.OnDeleteLoanConfirm)
        advanceUntilIdle()

        coVerify(exactly = 1) { deleteLoan(loanIdValue) }
        assertTrue(effects.any { it == LoanDetailEffect.LoanDeleted })
        job.cancel()
    }

    @Test
    fun `a loan that vanishes from byId emits LoanDeleted instead of spinning forever`() = runTest {
        val loans = MutableStateFlow<Loan?>(loan)
        every { loanRepository.byId(loanIdValue) } returns loans
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())
        val vm = viewModel()
        val effects = mutableListOf<LoanDetailEffect>()
        val job = launch { vm.effect.collect { effects.add(it) } }
        advanceUntilIdle()

        loans.value = null
        advanceUntilIdle()

        assertEquals(listOf<LoanDetailEffect>(LoanDetailEffect.LoanDeleted), effects)
        job.cancel()
    }

    @Test
    fun `OnDeleteLoanConfirm emits LoanDeleted once even though its own soft delete re-emits null`() = runTest {
        val loans = MutableStateFlow<Loan?>(loan)
        every { loanRepository.byId(loanIdValue) } returns loans
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())
        coEvery { deleteLoan(loanIdValue) } coAnswers { loans.value = null }
        val vm = viewModel()
        val effects = mutableListOf<LoanDetailEffect>()
        val job = launch { vm.effect.collect { effects.add(it) } }
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.OnDeleteLoanClick)
        vm.onIntent(LoanDetailIntent.OnDeleteLoanConfirm)
        advanceUntilIdle()

        assertEquals(1, effects.count { it == LoanDetailEffect.LoanDeleted })
        job.cancel()
    }

    @Test
    fun `OnDeleteLoanConfirm with DeleteLoanUseCase throwing emits ShowError and clears pendingDeleteLoan`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())
        coEvery { deleteLoan(any()) } throws DomainException.NotFound("loan-ghost")
        val vm = viewModel()
        val effects = mutableListOf<LoanDetailEffect>()
        val job = launch { vm.effect.collect { effects.add(it) } }
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.OnDeleteLoanClick)
        vm.onIntent(LoanDetailIntent.OnDeleteLoanConfirm)
        advanceUntilIdle()

        val showError = effects.filterIsInstance<LoanDetailEffect.ShowError>().firstOrNull()
        checkNotNull(showError) { "Expected ShowError effect but got: $effects" }
        assertEquals("No encontré eso", showError.message)
        assertFalse(vm.state.value.pendingDeleteLoan)
        job.cancel()
    }

    @Test
    fun `OnDeleteLoanConfirm dispatched twice before the first resolves calls DeleteLoanUseCase once`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())
        val gate = CompletableDeferred<Unit>()
        coEvery { deleteLoan(any()) } coAnswers { gate.await() }
        val vm = viewModel()
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.OnDeleteLoanClick)
        vm.onIntent(LoanDetailIntent.OnDeleteLoanConfirm)
        vm.onIntent(LoanDetailIntent.OnDeleteLoanConfirm)
        advanceUntilIdle()

        coVerify(exactly = 1) { deleteLoan(any()) }
        gate.complete(Unit)
    }

    @Test
    fun `OnDeletePaymentConfirm calls LoanPaymentRepository delete with the pending id and closes the confirmation`() =
        runTest {
            every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
            every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(listOf(payment("pay-1", 30_000L)))
            coEvery { loanPaymentRepository.delete(any()) } returns Unit
            val vm = viewModel()
            advanceUntilIdle()

            vm.onIntent(LoanDetailIntent.OnDeletePaymentClick("pay-1"))
            vm.onIntent(LoanDetailIntent.OnDeletePaymentConfirm)
            advanceUntilIdle()

            coVerify(exactly = 1) { loanPaymentRepository.delete(LoanPaymentId("pay-1")) }
            assertNull(vm.state.value.pendingDeletePaymentId)
        }

    @Test
    fun `remaining follows the repository flow after a delete with no manual refresh`() = runTest {
        val payments = MutableStateFlow(listOf(payment("pay-1", 30_000L), payment("pay-2", 20_000L)))
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns payments
        coEvery { loanPaymentRepository.delete(LoanPaymentId("pay-2")) } coAnswers {
            payments.update { list -> list.filterNot { it.id == LoanPaymentId("pay-2") } }
        }
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals("S/\u00A0600.00", checkNotNull(vm.state.value.summary).remaining)

        vm.onIntent(LoanDetailIntent.OnDeletePaymentClick("pay-2"))
        vm.onIntent(LoanDetailIntent.OnDeletePaymentConfirm)
        advanceUntilIdle()

        assertEquals("S/\u00A0800.00", checkNotNull(vm.state.value.summary).remaining)
        assertEquals(listOf("pay-1"), vm.state.value.payments.map { it.paymentId })
    }

    @Test
    fun `OnDeletePaymentConfirm with LoanPaymentRepository delete throwing emits ShowError with the Spanish message`() =
        runTest {
            every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
            every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(listOf(payment("pay-1", 30_000L)))
            coEvery { loanPaymentRepository.delete(any()) } throws DomainException.NotFound("loan-payment-ghost")
            val vm = viewModel()
            val effects = mutableListOf<LoanDetailEffect>()
            val job = launch { vm.effect.collect { effects.add(it) } }
            advanceUntilIdle()

            vm.onIntent(LoanDetailIntent.OnDeletePaymentClick("pay-1"))
            vm.onIntent(LoanDetailIntent.OnDeletePaymentConfirm)
            advanceUntilIdle()

            val showError = effects.filterIsInstance<LoanDetailEffect.ShowError>().firstOrNull()
            checkNotNull(showError) { "Expected ShowError effect but got: $effects" }
            assertEquals("No encontré eso", showError.message)
            job.cancel()
        }

    @Test
    fun `OnDeletePaymentConfirm dispatched twice before the first resolves calls delete once`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(listOf(payment("pay-1", 30_000L)))
        val gate = CompletableDeferred<Unit>()
        coEvery { loanPaymentRepository.delete(any()) } coAnswers { gate.await() }
        val vm = viewModel()
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.OnDeletePaymentClick("pay-1"))
        vm.onIntent(LoanDetailIntent.OnDeletePaymentConfirm)
        vm.onIntent(LoanDetailIntent.OnDeletePaymentConfirm)
        advanceUntilIdle()

        coVerify(exactly = 1) { loanPaymentRepository.delete(any()) }
        gate.complete(Unit)
    }

    @Test
    fun `OnPaymentConfirm calls RegisterLoanPaymentUseCase with the entered fields and the clock's time of day`() =
        runTest {
            every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
            every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())
            coEvery { registerLoanPayment(any()) } returns Unit
            val vm = viewModel()
            advanceUntilIdle()

            val paymentDate = LocalDate(2026, Month.MARCH, 4)
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("400000"))
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentMethodChange(PaymentMethod.Transfer))
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentDateSelected(paymentDate))
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentNoteChange("Abono parcial"))
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
            advanceUntilIdle()

            val insert = slot<LoanPaymentInsert>()
            coVerify(exactly = 1) { registerLoanPayment(capture(insert)) }
            assertEquals(loanIdValue, insert.captured.loanId)
            assertEquals(Money(400_000L), insert.captured.amount)
            assertEquals(PaymentMethod.Transfer, insert.captured.method)
            assertEquals(LocalDateTime(paymentDate, LocalTime(14, 30)), insert.captured.paidAt)
            assertEquals("Abono parcial", insert.captured.note)
            assertNull(vm.state.value.payment)
        }

    @Test
    fun `a payment that fails to save says why in its open sheet`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())
        val error: DomainException = DomainException.ValidationError(
            "Payment of 999900 exceeds remaining balance of 100000",
            ValidationCode.PaymentExceedsBalance,
        )
        coEvery { registerLoanPayment(any()) } throws error
        val vm: LoanDetailViewModel = viewModel()
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("999900"))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
        advanceUntilIdle()

        assertEquals("El abono es mayor que lo que falta pagar", vm.state.value.payment?.failureMessage)
        assertEquals("999900", vm.state.value.payment?.amountDigits)
        coVerify(exactly = 1) { registerLoanPayment(any()) }
    }

    @Test
    fun `OnPaymentConfirm dispatched twice before the first resolves calls RegisterLoanPaymentUseCase once`() =
        runTest {
            every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
            every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())
            val gate = CompletableDeferred<Unit>()
            coEvery { registerLoanPayment(any()) } coAnswers { gate.await() }
            val vm = viewModel()
            advanceUntilIdle()

            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("400000"))
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
            advanceUntilIdle()

            coVerify(exactly = 1) { registerLoanPayment(any()) }
            gate.complete(Unit)
        }

    @Test
    fun `OnEditPaymentClick prefills the payment form from the loaded payment`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(
            listOf(payment("pay-1", amount = 30_000L, note = "Efectivo de agosto")),
        )
        val vm = viewModel()
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnEditPaymentClick("pay-1"))
        advanceUntilIdle()

        val form = checkNotNull(vm.state.value.payment)
        assertEquals("30000", form.amountDigits)
        assertEquals(PaymentMethod.Cash, form.method)
        assertEquals(LocalDate(2026, Month.AUGUST, 5), form.date)
        assertEquals("Efectivo de agosto", form.note)
        assertEquals("pay-1", form.editingPaymentId)
    }

    @Test
    fun `OnPaymentConfirm while editing calls UpdateLoanPaymentUseCase and preserves the original time of day`() =
        runTest {
            every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
            every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(listOf(payment("pay-1", 30_000L)))
            coEvery { updateLoanPayment(any()) } returns Unit
            val vm = viewModel()
            advanceUntilIdle()

            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnEditPaymentClick("pay-1"))
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("45000"))
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
            advanceUntilIdle()

            val update = slot<LoanPaymentUpdate>()
            coVerify(exactly = 1) { updateLoanPayment(capture(update)) }
            coVerify(exactly = 0) { registerLoanPayment(any()) }
            assertEquals(LoanPaymentId("pay-1"), update.captured.id)
            assertEquals(Money(45_000L), update.captured.amount)
            assertEquals(LocalDateTime.parse("2026-08-05T09:00:00"), update.captured.paidAt)
            assertNull(vm.state.value.payment)
        }

    @Test
    fun `OnPaymentConfirm while editing composes a newly picked date with the original time of day`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(listOf(payment("pay-1", 30_000L)))
        coEvery { updateLoanPayment(any()) } returns Unit
        val vm = viewModel()
        advanceUntilIdle()

        val newDate = LocalDate(2026, Month.MARCH, 4)
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnEditPaymentClick("pay-1"))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentDateSelected(newDate))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
        advanceUntilIdle()

        val update = slot<LoanPaymentUpdate>()
        coVerify(exactly = 1) { updateLoanPayment(capture(update)) }
        assertEquals(LocalDateTime(newDate, LocalTime(9, 0)), update.captured.paidAt)
    }

    @Test
    fun `the payment sheet opens on TodayFlow's day, not the clock's`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())
        val christmas = LocalDate(2026, Month.DECEMBER, 25)
        todayDates.value = christmas
        val vm = viewModel()
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
        advanceUntilIdle()

        assertEquals(christmas, vm.state.value.payment?.today)
    }

    @Test
    fun `the edit-payment sheet opens on TodayFlow's day, not the clock's`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(listOf(payment("pay-1", 10_000L)))
        val christmas = LocalDate(2026, Month.DECEMBER, 25)
        todayDates.value = christmas
        val vm = viewModel()
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnEditPaymentClick("pay-1"))
        advanceUntilIdle()

        assertEquals(christmas, vm.state.value.payment?.today)
    }

    @Test
    fun `OnAddPaymentClick sets the sheet's amount ceiling to the loan's plain remaining`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(
            listOf(payment("pay-1", amount = 30_000L), payment("pay-2", amount = 20_000L)),
        )
        val vm = viewModel()
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
        advanceUntilIdle()

        assertEquals("S/\u00A0600.00", vm.state.value.payment?.maxAmountLabel)
    }

    @Test
    fun `OnEditPaymentClick sets the sheet's amount ceiling to remaining plus the edited payment's own amount`() =
        runTest {
            every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
            every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(
                listOf(payment("pay-1", amount = 30_000L), payment("pay-2", amount = 20_000L)),
            )
            val vm = viewModel()
            advanceUntilIdle()

            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnEditPaymentClick("pay-2"))
            advanceUntilIdle()

            assertEquals("S/\u00A0800.00", vm.state.value.payment?.maxAmountLabel)
        }

    @Test
    fun `remaining follows the repository flow after an edit with no manual refresh`() = runTest {
        val payments = MutableStateFlow(listOf(payment("pay-1", 30_000L), payment("pay-2", 20_000L)))
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns payments
        coEvery { updateLoanPayment(any()) } coAnswers {
            val edited = firstArg<LoanPaymentUpdate>()
            payments.update { list -> list.map { if (it.id == edited.id) it.copy(amount = edited.amount) else it } }
        }
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals("S/\u00A0600.00", checkNotNull(vm.state.value.summary).remaining)

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnEditPaymentClick("pay-2"))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("5000"))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
        advanceUntilIdle()

        assertEquals("S/\u00A0750.00", checkNotNull(vm.state.value.summary).remaining)
    }

    @Test
    fun `an edited payment that fails to save says why in its open sheet`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(listOf(payment("pay-1", 30_000L)))
        val error: DomainException = DomainException.ValidationError(
            "Payment of 999900 exceeds remaining balance of 100000",
            ValidationCode.PaymentExceedsBalance,
        )
        coEvery { updateLoanPayment(any()) } throws error
        val vm: LoanDetailViewModel = viewModel()
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnEditPaymentClick("pay-1"))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("999900"))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
        advanceUntilIdle()

        assertEquals("El abono es mayor que lo que falta pagar", vm.state.value.payment?.failureMessage)
        assertEquals("999900", vm.state.value.payment?.amountDigits)
        assertEquals("pay-1", vm.state.value.payment?.editingPaymentId)
    }

    @Test
    fun `every payment sheet opens and closes through intents`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())

        val vm = viewModel()
        advanceUntilIdle()
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
        advanceUntilIdle()

        PaymentSheet.entries.forEach { sheet ->
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentSheetRequested(sheet))
            advanceUntilIdle()
            assertEquals(sheet, vm.state.value.payment?.openSheet)

            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentSheetDismissed)
            advanceUntilIdle()
            assertNull(vm.state.value.payment?.openSheet)
        }
    }

    @Test
    fun `dismissing the payment form takes its open sheet with it`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())

        val vm = viewModel()
        advanceUntilIdle()
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentSheetRequested(PaymentSheet.Amount))
        advanceUntilIdle()
        assertEquals(PaymentSheet.Amount, vm.state.value.payment?.openSheet)

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentDismiss)
        advanceUntilIdle()

        assertNull(vm.state.value.payment)
    }

    @Test
    fun `a save in flight keeps the cap it was confirmed under when its own write re-emits`() = runTest {
        val payments = MutableStateFlow(emptyList<LoanPayment>())
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns payments
        val gate = CompletableDeferred<Unit>()
        coEvery { registerLoanPayment(any()) } coAnswers {
            payments.value = listOf(payment("pay-1", amount = 110_000L))
            gate.await()
        }
        val vm: LoanDetailViewModel = viewModel()
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("110000"))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
        advanceUntilIdle()

        assertEquals("pay-1", vm.state.value.payments.single().paymentId)
        assertEquals(110_000L, vm.state.value.payment?.remainingCents)
        gate.complete(Unit)
    }

    @Test
    fun `a loan is unreadable when either of its reads fails`() = runTest {
        val pairsWithOneFailed: List<Pair<Flow<Loan?>, Flow<List<LoanPayment>>>> =
            listOf(failedRead() to flowOf(emptyList()), flowOf(loan) to failedRead())

        pairsWithOneFailed.forEach { (loans: Flow<Loan?>, payments: Flow<List<LoanPayment>>) ->
            every { loanRepository.byId(loanIdValue) } returns loans
            every { loanPaymentRepository.byLoan(loanIdValue) } returns payments
            val vm: LoanDetailViewModel = viewModel()
            advanceUntilIdle()

            assertTrue(vm.state.value.isUnreadable)
        }
    }

    @Test
    fun `a loan still being read is not unreadable`() = runTest {
        every { loanRepository.byId(loanIdValue) } returns unfinishedRead()
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())
        val vm: LoanDetailViewModel = viewModel()

        advanceUntilIdle()

        assertNull(vm.state.value.summary)
        assertFalse(vm.state.value.isUnreadable)
    }

    private fun TestScope.openPaymentSheet(): LoanDetailViewModel {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns flowOf(emptyList())
        val vm: LoanDetailViewModel = viewModel()
        advanceUntilIdle()
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("5000"))
        return vm
    }

    private fun TestScope.confirmPayment(vm: LoanDetailViewModel) {
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
        advanceUntilIdle()
    }

    private fun failedWrite(): DomainException = DomainException.DatabaseError(IllegalStateException("disk full"))

    @Test
    fun `a failure told in the payment sheet is not told again on the page behind it`() = runTest {
        coEvery { registerLoanPayment(any()) } throws failedWrite()
        val vm: LoanDetailViewModel = openPaymentSheet()
        val effects: MutableList<LoanDetailEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effect -> effects.add(effect) } }

        confirmPayment(vm)

        assertEquals("Hubo un problema guardando tu data", vm.state.value.payment?.failureMessage)
        assertEquals(emptyList(), effects)
        job.cancel()
    }

    @Test
    fun `a new try takes the last failure out of the payment sheet`() = runTest {
        coEvery { registerLoanPayment(any()) } throws failedWrite()
        val vm: LoanDetailViewModel = openPaymentSheet()
        confirmPayment(vm)
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        coEvery { registerLoanPayment(any()) } coAnswers { gate.await() }

        confirmPayment(vm)

        val formInFlight: LoanPaymentFormUi = checkNotNull(vm.state.value.payment)
        assertTrue(formInFlight.isSaving)
        assertEquals(1, formInFlight.failureCount)
        assertNull(formInFlight.failureMessage)
        gate.complete(Unit)
    }

    @Test
    fun `any edit takes the last failure out of the payment sheet`() = runTest {
        coEvery { registerLoanPayment(any()) } throws failedWrite()
        val edits: List<LoanDetailIntent> = listOf(
            LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("4000"),
            LoanDetailIntent.PaymentFormIntent.OnPaymentMethodChange(PaymentMethod.Transfer),
            LoanDetailIntent.PaymentFormIntent.OnPaymentDateSelected(LocalDate(2026, Month.AUGUST, 9)),
            LoanDetailIntent.PaymentFormIntent.OnPaymentNoteChange("Yape"),
        )

        edits.forEach { edit ->
            val vm: LoanDetailViewModel = openPaymentSheet()
            confirmPayment(vm)
            assertEquals(1, vm.state.value.payment?.failureCount)

            vm.onIntent(edit)

            assertNull(checkNotNull(vm.state.value.payment).failureMessage, "$edit")
        }
    }

    @Test
    fun `looking at the amount pad leaves the last failure in the payment sheet`() = runTest {
        coEvery { registerLoanPayment(any()) } throws failedWrite()
        val vm: LoanDetailViewModel = openPaymentSheet()
        confirmPayment(vm)

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentSheetRequested(PaymentSheet.Amount))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentSheetDismissed)

        assertEquals("Hubo un problema guardando tu data", vm.state.value.payment?.failureMessage)
    }

    @Test
    fun `a payment that failed can be saved on the next try`() = runTest {
        coEvery { registerLoanPayment(any()) } throws failedWrite()
        val vm: LoanDetailViewModel = openPaymentSheet()
        confirmPayment(vm)
        assertEquals("5000", vm.state.value.payment?.amountDigits)
        coEvery { registerLoanPayment(any()) } returns Unit

        confirmPayment(vm)

        coVerify(exactly = 2) { registerLoanPayment(any()) }
        assertNull(vm.state.value.payment)
    }

    @Test
    fun `failing twice in the same words is two failures`() = runTest {
        coEvery { registerLoanPayment(any()) } throws failedWrite()
        val vm: LoanDetailViewModel = openPaymentSheet()

        confirmPayment(vm)
        confirmPayment(vm)

        assertEquals("Hubo un problema guardando tu data", vm.state.value.payment?.failureMessage)
        assertEquals(2, vm.state.value.payment?.failureCount)
    }

    @Test
    fun `a save that fails once its sheet is gone says so on the page`() = runTest {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        coEvery { registerLoanPayment(any()) } coAnswers { gate.await() }
        val vm: LoanDetailViewModel = openPaymentSheet()
        val effects: MutableList<LoanDetailEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effect -> effects.add(effect) } }
        confirmPayment(vm)

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentDismiss)
        gate.completeExceptionally(failedWrite())
        advanceUntilIdle()

        assertEquals(
            listOf<LoanDetailEffect>(LoanDetailEffect.ShowError("Hubo un problema guardando tu data")),
            effects,
        )
        job.cancel()
    }

    private fun TestScope.openPaymentSheetWhoseReadFails(): LoanDetailViewModel {
        every { loanRepository.byId(loanIdValue) } returns flowOf(loan)
        every { loanPaymentRepository.byLoan(loanIdValue) } returns readThatFailsAfter(emptyList())
        val vm: LoanDetailViewModel = viewModel()
        runCurrent()
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("5000"))
        return vm
    }

    private val toldReadFailure: List<LoanDetailEffect> =
        listOf(LoanDetailEffect.ShowReadError("No pudimos leer tu data"))

    @Test
    fun `a read that fails while a payment is saving is told on the page once the payment is saved`() = runTest {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        coEvery { registerLoanPayment(any()) } coAnswers { gate.await() }
        val vm: LoanDetailViewModel = openPaymentSheetWhoseReadFails()
        val effects: MutableList<LoanDetailEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effect -> effects.add(effect) } }
        confirmPayment(vm)
        assertTrue(vm.state.value.hasReadFailed)

        gate.complete(Unit)
        advanceUntilIdle()

        assertNull(vm.state.value.payment)
        assertEquals(toldReadFailure, effects)
        job.cancel()
    }

    @Test
    fun `a read that fails under the amount pad is told on the page once the payment sheet closes`() = runTest {
        val vm: LoanDetailViewModel = openPaymentSheetWhoseReadFails()
        val effects: MutableList<LoanDetailEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effect -> effects.add(effect) } }
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentSheetRequested(PaymentSheet.Amount))
        advanceUntilIdle()
        assertTrue(vm.state.value.hasReadFailed)
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("4000"))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentSheetDismissed)

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentDismiss)
        advanceUntilIdle()

        assertEquals(toldReadFailure, effects)
        job.cancel()
    }

    @Test
    fun `a failed try does not lose a read that failed under the payment sheet`() = runTest {
        coEvery { registerLoanPayment(any()) } throws failedWrite()
        val vm: LoanDetailViewModel = openPaymentSheetWhoseReadFails()
        val effects: MutableList<LoanDetailEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effect -> effects.add(effect) } }
        advanceUntilIdle()
        confirmPayment(vm)
        assertEquals("Hubo un problema guardando tu data", vm.state.value.payment?.failureMessage)

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentDismiss)
        advanceUntilIdle()

        assertEquals(toldReadFailure, effects)
        job.cancel()
    }

    @Test
    fun `a read that failed under the payment sheet waits for the sheet to close`() = runTest {
        val vm: LoanDetailViewModel = openPaymentSheetWhoseReadFails()
        val effects: MutableList<LoanDetailEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effect -> effects.add(effect) } }

        advanceUntilIdle()

        assertTrue(vm.state.value.hasReadFailed)
        assertNull(checkNotNull(vm.state.value.payment).failureMessage)
        assertEquals(emptyList(), effects)
        job.cancel()
    }

    @Test
    fun `a read failure told as the payment sheet closed is not told at the next close`() = runTest {
        val vm: LoanDetailViewModel = openPaymentSheetWhoseReadFails()
        val effects: MutableList<LoanDetailEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effect -> effects.add(effect) } }
        advanceUntilIdle()

        repeat(2) {
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentDismiss)
            vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
            advanceUntilIdle()
        }

        assertEquals(toldReadFailure, effects)
        job.cancel()
    }
}
