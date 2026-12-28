package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

internal val previewToday: LocalDate = LocalDate.parse("2026-12-28")

internal fun populatedEditPaymentPage(): EditPaymentPage.Editing = EditPaymentPage.Editing(
    stored = LoanPayment(
        id = LoanPaymentId("concert-0"),
        loanId = LoanId("concert"),
        amount = Money(cents = 5_500L),
        method = PaymentMethod.Cash,
        paidAt = LocalDateTime.parse("2026-12-20T12:00:00"),
        note = "",
    ),
    loan = Loan(
        id = LoanId("concert"),
        personName = "Ana Torres",
        personKey = "ana torres",
        principal = Money(cents = 18_000L),
        interestBps = 0,
        totalDue = Money(cents = 18_000L),
        note = "Entradas al concierto",
        lentAt = LocalDateTime.parse("2026-11-22T12:00:00"),
    ),
    paidByTheOthers = Money.Zero,
)
