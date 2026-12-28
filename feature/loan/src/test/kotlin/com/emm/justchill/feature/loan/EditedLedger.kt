package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.UpdateLoanPaymentUseCase
import com.emm.justchill.core.domain.loan.UpdateLoanUseCase
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.feature.loan.editloan.EditLoanViewModel
import com.emm.justchill.feature.loan.editpayment.EditPaymentViewModel
import com.emm.justchill.feature.loan.personloans.birthdayLunch
import com.emm.justchill.feature.loan.personloans.concertTickets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Instant

internal class EditedLedger(vararg stored: LoanWithPayments = arrayOf(concertTickets, birthdayLunch)) {

    val rows: StoredLedger = StoredLedger(*stored)
    val days: MutableStateFlow<LocalDate> = MutableStateFlow(today)
    private val todayFlow: FakeTodayFlow = FakeTodayFlow(days)
    private val noonOfToday: Clock = object : Clock {
        override fun now(): Instant =
            LocalDateTime(today, LocalTime(12, 0)).toInstant(lima, TransitionHandler.USE_OFFSET_BEFORE)
    }

    fun openLoan(loanId: String = "concert"): EditLoanViewModel = EditLoanViewModel(
        loanId = loanId,
        loanRepository = rows.loanRepository,
        loanPaymentRepository = rows.paymentRepository,
        personBalanceRepository = rows.balances,
        updateLoan = UpdateLoanUseCase(rows.loanRepository, rows.paymentRepository, noonOfToday, lima),
        loanUndoRepository = rows.loanUndo,
        todayFlow = todayFlow,
    )

    fun openPayment(paymentId: String = "concert-0"): EditPaymentViewModel = EditPaymentViewModel(
        paymentId = paymentId,
        loanRepository = rows.loanRepository,
        loanPaymentRepository = rows.paymentRepository,
        updatePayment = UpdateLoanPaymentUseCase(rows.loanRepository, rows.paymentRepository, noonOfToday, lima),
        loanPaymentUndoRepository = rows.paymentUndo,
        todayFlow = todayFlow,
    )
}
