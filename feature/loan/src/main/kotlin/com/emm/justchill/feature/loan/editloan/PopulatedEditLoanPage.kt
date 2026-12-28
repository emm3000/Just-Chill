package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

internal val previewToday: LocalDate = LocalDate.parse("2026-12-28")

internal fun populatedEditLoanPage(): EditLoanPage.Editing = EditLoanPage.Editing(
    stored = Loan(
        id = LoanId("concert"),
        personName = "Ana Torres",
        personKey = "ana torres",
        principal = Money(cents = 18_000L),
        interestBps = 0,
        totalDue = Money(cents = 18_000L),
        note = "Entradas al concierto",
        lentAt = LocalDateTime.parse("2026-11-22T12:00:00"),
    ),
    payments = emptyList(),
    balances = emptyList(),
)
