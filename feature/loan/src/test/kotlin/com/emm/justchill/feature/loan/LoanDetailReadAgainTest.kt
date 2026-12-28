package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.DeleteLoanUseCase
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.loan.RegisterLoanPaymentUseCase
import com.emm.justchill.core.domain.loan.UpdateLoanPaymentUseCase
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val ATTEMPTS_PER_READ: Int = 4

class LoanDetailReadAgainTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val firstPayment: LoanPayment = LoanPayment(
        id = LoanPaymentId("pay-1"),
        loanId = unpaidLoan.id,
        amount = Money(30_000L),
        method = PaymentMethod.Cash,
        paidAt = LocalDateTime.parse("2026-08-05T09:00:00"),
        note = "",
    )

    private val loans: FakeLoanRepository = FakeLoanRepository(unpaidLoan)
    private val payments: FakeLoanPaymentRepository = FakeLoanPaymentRepository(firstPayment)

    private fun viewModel(): LoanDetailViewModel = LoanDetailViewModel(
        loanId = unpaidLoan.id.value,
        loanRepository = loans,
        loanPaymentRepository = payments,
        deleteLoan = DeleteLoanUseCase(loans),
        registerLoanPayment = RegisterLoanPaymentUseCase(loans, payments, FixedPaymentId, noonInLima, lima),
        updateLoanPayment = UpdateLoanPaymentUseCase(loans, payments, noonInLima, lima),
        todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, 8, 10))),
        clock = noonInLima,
        zone = lima,
    )

    private fun TestScope.openLoanWhoseReadFailed(): LoanDetailViewModel {
        val vm: LoanDetailViewModel = viewModel()
        advanceUntilIdle()
        payments.breakListReads()
        advanceUntilIdle()
        assertTrue(vm.state.value.hasReadFailed)
        return vm
    }

    private fun TestScope.savePayment(vm: LoanDetailViewModel) {
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("20000"))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
        advanceUntilIdle()
    }

    @Test
    fun `a payment saved after a failed read appears on the page`() = runTest {
        val vm: LoanDetailViewModel = openLoanWhoseReadFailed()
        payments.repairListReads()

        savePayment(vm)

        assertEquals(listOf("pay-1", FixedPaymentId.id), vm.state.value.payments.map { it.paymentId })
        assertEquals("S/\u00A0500.00", vm.state.value.summary?.remaining)
    }

    @Test
    fun `a payment edited after a failed read shows its new amount`() = runTest {
        val vm: LoanDetailViewModel = openLoanWhoseReadFailed()
        payments.repairListReads()

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnEditPaymentClick("pay-1"))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("45000"))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
        advanceUntilIdle()

        assertEquals("S/\u00A0450.00", vm.state.value.payments.single().amount)
    }

    @Test
    fun `a payment deleted after a failed read leaves the page`() = runTest {
        val vm: LoanDetailViewModel = openLoanWhoseReadFailed()
        payments.repairListReads()

        deletePayment(vm)

        assertEquals(emptyList(), vm.state.value.payments)
        assertEquals("S/\u00A01,000.00", vm.state.value.summary?.remaining)
    }

    @Test
    fun `a read that works again clears the failure`() = runTest {
        val vm: LoanDetailViewModel = openLoanWhoseReadFailed()
        payments.repairListReads()

        savePayment(vm)

        assertFalse(vm.state.value.hasReadFailed)
    }

    @Test
    fun `a write after a read that worked reads nothing again`() = runTest {
        val vm: LoanDetailViewModel = viewModel()
        advanceUntilIdle()

        savePayment(vm)

        assertEquals(listOf("pay-1", FixedPaymentId.id), vm.state.value.payments.map { it.paymentId })
        assertEquals(1, payments.listReads)
    }

    @Test
    fun `a payment that fails to save starts no read`() = runTest {
        val vm: LoanDetailViewModel = openLoanWhoseReadFailed()
        val readsBeforeWriting: Int = payments.listReads
        payments.isWritable = false

        savePayment(vm)

        assertEquals("Hubo un problema guardando tu data", vm.state.value.payment?.failureMessage)
        assertEquals(readsBeforeWriting, payments.listReads)
    }

    @Test
    fun `a payment that fails to be deleted starts no read`() = runTest {
        val vm: LoanDetailViewModel = openLoanWhoseReadFailed()
        val effects: List<LoanDetailEffect> = recordEffects(vm)
        runCurrent()
        val readsBeforeDeleting: Int = payments.listReads
        payments.isWritable = false

        deletePayment(vm)

        assertTrue(LoanDetailEffect.ShowError("Hubo un problema guardando tu data") in effects)
        assertEquals(readsBeforeDeleting, payments.listReads)
    }

    @Test
    fun `a second write while the read is being retried starts no second read`() = runTest {
        val vm: LoanDetailViewModel = openLoanWhoseReadFailed()
        val readsBeforeWriting: Int = payments.listReads

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("20000"))
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
        runCurrent()
        deletePayment(vm)

        assertEquals(ATTEMPTS_PER_READ, payments.listReads - readsBeforeWriting)
    }

    @Test
    fun `a page whose read fails again after a write stays outdated`() = runTest {
        val vm: LoanDetailViewModel = openLoanWhoseReadFailed()

        savePayment(vm)

        assertNull(vm.state.value.payment)
        assertEquals("S/\u00A0700.00", vm.state.value.summary?.remaining)
        assertTrue(vm.state.value.isOutdated)
    }

    @Test
    fun `a read failure healed by the save is never told`() = runTest {
        val vm: LoanDetailViewModel = viewModel()
        val effects: List<LoanDetailEffect> = recordEffects(vm)
        advanceUntilIdle()
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentAmountChange("20000"))
        payments.breakListReads()
        advanceUntilIdle()
        assertTrue(vm.state.value.hasReadFailed)
        payments.repairListReads()

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnPaymentConfirm)
        advanceUntilIdle()

        assertNull(vm.state.value.payment)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `returning after a failed read shows the loan as it was edited`() = runTest {
        val vm: LoanDetailViewModel = openLoanWhoseReadFailed()

        vm.onIntent(LoanDetailIntent.ScreenVisibilityChanged(isShown = false))
        loans.update(unpaidLoan.copy(totalDue = Money(80_000L)))
        payments.repairListReads()
        vm.onIntent(LoanDetailIntent.ScreenVisibilityChanged(isShown = true))
        advanceUntilIdle()

        assertEquals("S/\u00A0500.00", vm.state.value.summary?.remaining)
    }

    @Test
    fun `leaving after a failed read starts no read`() = runTest {
        val vm: LoanDetailViewModel = openLoanWhoseReadFailed()
        val readsBeforeLeaving: Int = payments.listReads

        vm.onIntent(LoanDetailIntent.ScreenVisibilityChanged(isShown = false))
        advanceUntilIdle()

        assertEquals(readsBeforeLeaving, payments.listReads)
    }

    @Test
    fun `a read that fails under another screen leaves no message for the return`() = runTest {
        val vm: LoanDetailViewModel = viewModel()
        val effects: List<LoanDetailEffect> = recordEffects(vm)
        advanceUntilIdle()

        vm.onIntent(LoanDetailIntent.ScreenVisibilityChanged(isShown = false))
        payments.breakListReads()
        advanceUntilIdle()

        assertTrue(vm.state.value.hasReadFailed)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a payment sheet opened on an outdated page names no maximum`() = runTest {
        val vm: LoanDetailViewModel = openLoanWhoseReadFailed()

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)

        assertNull(checkNotNull(vm.state.value.payment).maxAmountLabel)
    }

    @Test
    fun `a payment edited on an outdated page names no maximum`() = runTest {
        val vm: LoanDetailViewModel = openLoanWhoseReadFailed()

        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnEditPaymentClick("pay-1"))

        assertNull(checkNotNull(vm.state.value.payment).maxAmountLabel)
    }

    @Test
    fun `a read that fails under the payment sheet takes its maximum away`() = runTest {
        val vm: LoanDetailViewModel = viewModel()
        advanceUntilIdle()
        vm.onIntent(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick)
        assertEquals("S/\u00A0700.00", vm.state.value.payment?.maxAmountLabel)

        payments.breakListReads()
        advanceUntilIdle()

        assertNull(checkNotNull(vm.state.value.payment).maxAmountLabel)
    }

    private fun TestScope.recordEffects(vm: LoanDetailViewModel): List<LoanDetailEffect> {
        val effects: MutableList<LoanDetailEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect { effects += it } }
        return effects
    }

    private fun TestScope.deletePayment(vm: LoanDetailViewModel) {
        vm.onIntent(LoanDetailIntent.OnDeletePaymentClick("pay-1"))
        vm.onIntent(LoanDetailIntent.OnDeletePaymentConfirm)
        advanceUntilIdle()
    }
}
