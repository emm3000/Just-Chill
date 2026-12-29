package com.emm.justchill.shell

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.loan.PersonLoansRepository
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.loan.AddPaymentRoute
import com.emm.justchill.feature.loan.addloan.AddLoanIntent
import com.emm.justchill.feature.loan.addloan.AddLoanPrompt
import com.emm.justchill.feature.loan.addloan.AddLoanViewModel
import com.emm.justchill.feature.loan.addpayment.AddPaymentAttempt
import com.emm.justchill.feature.loan.addpayment.AddPaymentIntent
import com.emm.justchill.feature.loan.addpayment.AddPaymentViewModel
import com.emm.justchill.feature.transaction.capture.AddTransactionIntent
import com.emm.justchill.feature.transaction.capture.AddTransactionViewModel
import com.emm.justchill.feature.transaction.capture.PadPrompt
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.core.module.Module
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private const val MOVEMENT_DRAFT: String = """{"amount":"18","movementId":"noted"}"""
private const val LOAN_DRAFT: String = """{"amount":"18","loanId":"noted"}"""
private const val PAYMENT_DRAFT: String = """{"amount":"18","paymentId":"noted"}"""

@RunWith(RobolectricTestRunner::class)
class AlreadyNotedPadsTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()
    private val noon: LocalDateTime = LocalDateTime(2026, Month.AUGUST, 14, 12, 0)
    private val fixedDay: Module = module {
        factory<TodayFlow> { FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.AUGUST, 15))) }
    }

    @get:Rule(order = 0)
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    @get:Rule(order = 1)
    val host: AppHostRule = AppHostRule(
        overrides = module { includes(fixedDay, ledgerOver(testDispatcher)) },
    )

    @Test
    fun `three more touches after the notice store no movement`() = padTest {
        val pad: AddTransactionViewModel = movementPadAfterItsNotice()

        repeat(3) { touch(pad) }

        assertEquals(emptyList(), movements())
        assertEquals(PadPrompt.AlreadyNoted, pad.state.value.prompt)
        pad.viewModelScope.cancel()
    }

    @Test
    fun `another amount after the notice stores one movement`() = padTest {
        val pad: AddTransactionViewModel = movementPadAfterItsNotice()

        pad.onIntent(AddTransactionIntent.OnKeyPressed(KeypadKey.Digit(5)))
        touch(pad)

        assertEquals(listOf(Money(18_500L)), movements().map(Transaction::amount))
        pad.viewModelScope.cancel()
    }

    @Test
    fun `three more touches after the notice store no debt`() = padTest {
        val pad: AddLoanViewModel = loanPadAfterItsNotice()

        repeat(3) { touch(pad) }

        assertEquals(emptyList(), debts())
        assertEquals(AddLoanPrompt.AlreadyNoted, pad.state.value.prompt)
        pad.viewModelScope.cancel()
    }

    @Test
    fun `another amount after the notice stores one debt`() = padTest {
        val pad: AddLoanViewModel = loanPadAfterItsNotice()

        pad.onIntent(AddLoanIntent.OnKeyPressed(KeypadKey.Digit(5)))
        touch(pad)

        assertEquals(listOf(Money(18_500L)), debts().map { it.balance.loan.principal })
        pad.viewModelScope.cancel()
    }

    @Test
    fun `three more touches after the notice store no payment`() = padTest {
        val pad: AddPaymentViewModel = paymentPadAfterItsNotice()

        repeat(3) { touch(pad) }

        assertEquals(listOf(Money(1_800L)), payments().map(LoanPayment::amount))
        assertIs<AddPaymentAttempt.AlreadyNoted>(pad.state.value.attempt)
        pad.viewModelScope.cancel()
    }

    @Test
    fun `another amount after the notice stores one payment`() = padTest {
        val pad: AddPaymentViewModel = paymentPadAfterItsNotice()

        pad.onIntent(AddPaymentIntent.OnKeyPressed(KeypadKey.Digit(5)))
        touch(pad)

        assertEquals(setOf(Money(1_800L), Money(18_500L)), payments().map(LoanPayment::amount).toSet())
        assertEquals(2, payments().size)
        pad.viewModelScope.cancel()
    }

    private suspend fun TestScope.movementPadAfterItsNotice(): AddTransactionViewModel {
        host.get<AccountRepository>().create(AccountUpsert(AccountId("yape"), "Yape"))
        val noted = TransactionInsert(
            type = TransactionType.Spend,
            amount = Money(1_800L),
            description = "",
            categoryId = null,
            occurredAt = noon,
            accountId = AccountId("yape"),
        )
        host.get<TransactionRepository>().create(TransactionId("noted"), noted)
        host.get<TransactionUndoRepository>().deleteWithUndo(TransactionId("noted"))

        val pad: AddTransactionViewModel = host.app.koin.get { parametersOf(draft(MOVEMENT_DRAFT)) }
        pad.onIntent(AddTransactionIntent.OnResumed)
        advanceUntilIdle()
        touch(pad)
        assertEquals(PadPrompt.AlreadyNoted, pad.state.value.prompt)
        return pad
    }

    private suspend fun TestScope.loanPadAfterItsNotice(): AddLoanViewModel {
        lendToAna("noted", Money(1_800L))
        host.get<LoanRepository>().delete(LoanId("noted"))

        val pad: AddLoanViewModel = host.app.koin.get { parametersOf(draft(LOAN_DRAFT)) }
        pad.onIntent(AddLoanIntent.OnResumed)
        advanceUntilIdle()
        touch(pad)
        assertEquals(AddLoanPrompt.AlreadyNoted, pad.state.value.prompt)
        return pad
    }

    private suspend fun TestScope.paymentPadAfterItsNotice(): AddPaymentViewModel {
        lendToAna("fares", Money(100_000L))
        host.get<LoanPaymentRepository>().create(
            LoanPayment(LoanPaymentId("noted"), LoanId("fares"), Money(1_800L), PaymentMethod.Cash, noon, note = ""),
        )

        val route = AddPaymentRoute("ana", "Ana", LoanDirection.Lent)
        val pad: AddPaymentViewModel = host.app.koin.get { parametersOf(route, draft(PAYMENT_DRAFT)) }
        pad.onIntent(AddPaymentIntent.OnResumed)
        advanceUntilIdle()
        assertIs<AddPaymentAttempt.AlreadyNoted>(pad.state.value.attempt)
        return pad
    }

    private fun draft(json: String): SavedStateHandle = SavedStateHandle(mapOf("draft" to json))

    private fun TestScope.touch(pad: AddTransactionViewModel) {
        pad.onIntent(AddTransactionIntent.OnNoCategoryPicked)
        advanceUntilIdle()
    }

    private fun TestScope.touch(pad: AddLoanViewModel) {
        pad.onIntent(AddLoanIntent.OnPersonPicked("Ana"))
        advanceUntilIdle()
    }

    private fun TestScope.touch(pad: AddPaymentViewModel) {
        pad.onIntent(AddPaymentIntent.OnSaveClicked)
        advanceUntilIdle()
    }

    private suspend fun lendToAna(id: String, principal: Money) {
        val _: Loan = host.get<CreateLoanUseCase>()(
            LoanId(id),
            LoanInsert(
                direction = LoanDirection.Lent,
                personName = "Ana",
                principal = principal,
                interestBps = 0,
                note = "",
                lentAt = noon,
            ),
        )
    }

    private suspend fun movements(): List<Transaction> =
        host.get<TransactionRepository>().allInRange("2026-01-01", "2027-01-01").first()

    private suspend fun debts(): List<LoanWithPayments> =
        host.get<PersonLoansRepository>().loansInBothDirections("ana").first()

    private suspend fun payments(): List<LoanPayment> = debts().flatMap(LoanWithPayments::payments)

    private fun padTest(body: suspend TestScope.() -> Unit): TestResult = runTest(testDispatcher) { body() }
}
