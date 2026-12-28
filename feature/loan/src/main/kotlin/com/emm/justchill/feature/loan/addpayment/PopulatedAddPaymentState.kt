package com.emm.justchill.feature.loan.addpayment

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.TypedAmount
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

private val PreviewToday: LocalDate = LocalDate(2026, Month.DECEMBER, 28)

private val PreviewLoan: Loan = Loan(
    id = LoanId("concert"),
    personName = "Ana Torres",
    personKey = "ana torres",
    principal = Money(24_500L),
    interestBps = 0,
    totalDue = Money(24_500L),
    note = "Entradas al concierto",
    lentAt = LocalDateTime(2026, Month.NOVEMBER, 22, 12, 0),
)

internal fun populatedAddPaymentState(): AddPaymentUiState = AddPaymentUiState(
    today = PreviewToday,
    personName = "Ana Torres",
    direction = LoanDirection.Lent,
    typed = TypedAmount("100"),
    owed = OwedLoans.Loaded(
        LoansWithPerson("ana torres", LoanDirection.Lent, listOf(LoanBalance(PreviewLoan, Money.Zero))),
    ),
)
