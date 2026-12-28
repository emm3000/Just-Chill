package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.DeleteLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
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
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LoanDetailPaymentRequestTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    @Test
    fun `the message asks for the remaining of a loan with payments`() = runTest {
        assertEquals(listOf("Me debes S/\u00A0700.00, ¿me yapeas?"), messagesSharedFrom(unpaidLoan, paid(30_000L)))
    }

    @Test
    fun `a note that titles the page says what the money was for`() = runTest {
        assertEquals(
            listOf("Me debes S/\u00A01,000.00 por «Almuerzo», ¿me yapeas?"),
            messagesSharedFrom(unpaidLoan.copy(note = " Almuerzo ")),
        )
    }

    @Test
    fun `a note too long to title the page stays out of the message`() = runTest {
        val longNote: String = "a".repeat(LONGEST_NOTE_AS_TITLE + 1)

        assertEquals(
            listOf("Me debes S/\u00A01,000.00, ¿me yapeas?"),
            messagesSharedFrom(unpaidLoan.copy(note = longNote)),
        )
    }

    @Test
    fun `a note of several lines stays out of the message`() = runTest {
        assertEquals(
            listOf("Me debes S/\u00A01,000.00, ¿me yapeas?"),
            messagesSharedFrom(unpaidLoan.copy(note = "Taxi\nno me contesta")),
        )
    }

    @Test
    fun `a loan with money left offers its message`() = runTest {
        val vm: LoanDetailViewModel = openLoan(unpaidLoan, FakeLoanPaymentRepository(paid(99_999L)))

        assertTrue(vm.state.value.hasPaymentRequest)
        assertTrue(vm.state.value.canSharePaymentRequest)
    }

    @Test
    fun `a settled loan offers no message`() = runTest {
        val vm: LoanDetailViewModel = openLoan(unpaidLoan, FakeLoanPaymentRepository(paid(100_000L)))

        assertEquals("S/\u00A00.00", vm.state.value.summary?.remaining)
        assertFalse(vm.state.value.hasPaymentRequest)
    }

    @Test
    fun `an overpaid loan offers no message`() = runTest {
        val vm: LoanDetailViewModel = openLoan(unpaidLoan, FakeLoanPaymentRepository(paid(100_001L)))

        assertEquals(-1L, vm.state.value.summary?.remainingCents)
        assertFalse(vm.state.value.hasPaymentRequest)
    }

    @Test
    fun `an outdated loan keeps its message offered`() = runTest {
        val vm: LoanDetailViewModel = openOutdatedLoan()

        assertTrue(vm.state.value.hasPaymentRequest)
    }

    @Test
    fun `an outdated loan cannot share its message`() = runTest {
        val vm: LoanDetailViewModel = openOutdatedLoan()

        assertFalse(vm.state.value.canSharePaymentRequest)
    }

    @Test
    fun `asking from an outdated loan shares nothing`() = runTest {
        val vm: LoanDetailViewModel = openOutdatedLoan()

        assertEquals(emptyList(), messagesSharedOnClick(vm))
    }

    @Test
    fun `asking from a settled loan shares nothing`() = runTest {
        assertEquals(emptyList(), messagesSharedFrom(unpaidLoan, paid(100_000L)))
    }

    private fun paid(cents: Long): LoanPayment = LoanPayment(
        id = LoanPaymentId("pay-1"),
        loanId = unpaidLoan.id,
        amount = Money(cents),
        method = PaymentMethod.Cash,
        paidAt = LocalDateTime.parse("2026-08-05T09:00:00"),
        note = "",
    )

    private fun TestScope.messagesSharedFrom(loan: Loan, vararg payments: LoanPayment): List<String> =
        messagesSharedOnClick(openLoan(loan, FakeLoanPaymentRepository(*payments)))

    private fun TestScope.messagesSharedOnClick(vm: LoanDetailViewModel): List<String> {
        val effects: MutableList<LoanDetailEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect { effects += it } }
        vm.onIntent(LoanDetailIntent.OnPaymentRequestClick)
        advanceUntilIdle()
        return effects.filterIsInstance<LoanDetailEffect.SharePaymentRequest>().map { it.message }
    }

    private fun TestScope.openOutdatedLoan(): LoanDetailViewModel {
        val payments = FakeLoanPaymentRepository(paid(30_000L))
        val vm: LoanDetailViewModel = openLoan(unpaidLoan, payments)
        payments.breakListReads()
        advanceUntilIdle()
        assertTrue(vm.state.value.isOutdated)
        return vm
    }

    private fun TestScope.openLoan(loan: Loan, payments: FakeLoanPaymentRepository): LoanDetailViewModel {
        val loans = FakeLoanRepository(loan)
        val vm = LoanDetailViewModel(
            loanId = loan.id.value,
            loanRepository = loans,
            loanPaymentRepository = payments,
            deleteLoan = DeleteLoanUseCase(loans),
            registerLoanPayment = RegisterLoanPaymentUseCase(loans, payments, FixedPaymentId, noonInLima, lima),
            updateLoanPayment = UpdateLoanPaymentUseCase(loans, payments, noonInLima, lima),
            todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, 8, 10))),
            clock = noonInLima,
            zone = lima,
        )
        advanceUntilIdle()
        return vm
    }
}
