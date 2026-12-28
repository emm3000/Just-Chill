package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlin.time.Clock
import kotlin.time.Instant

val today: LocalDate = LocalDate(2026, Month.DECEMBER, 28)

val lima: TimeZone = TimeZoneContext.System.get("America/Lima")

val noonInLima: Clock = object : Clock {
    override fun now(): Instant = Instant.parse("2026-08-10T17:00:00Z")
}

const val OUTDATED_NOTICE: String = "Tus últimos cambios pueden no verse aquí: regresa y entra otra vez."

const val REQUEST_ACTION: String = "Compartir mensaje para cobrar"

val unpaidLoan: Loan = Loan(
    id = LoanId("loan-1"),
    personName = "Ana",
    personKey = "ana",
    principal = Money(100_000L),
    interestBps = 0,
    totalDue = Money(100_000L),
    note = "",
    lentAt = LocalDateTime.parse("2026-08-01T12:00:00"),
)

fun paymentForm(amountDigits: String = "", remainingCents: Long? = 16_000L): LoanPaymentFormUi = LoanPaymentFormUi(
    loanId = "loan-1",
    today = LocalDate(2026, 8, 22),
    remainingCents = remainingCents,
    amountDigits = amountDigits,
)

fun loanSummary(note: String = "", direction: LoanDirection = LoanDirection.Lent): LoanSummaryUi = LoanSummaryUi(
    personName = "María",
    principal = "S/ 100.00",
    interestPercentLabel = "0%",
    totalDue = "S/ 100.00",
    paidSoFar = "S/ 0.00",
    remaining = "S/ 100.00",
    remainingCents = 10_000L,
    readableLentAt = "1 de agosto de 2026",
    note = note,
    direction = direction,
)

fun paymentRow(id: String = "pay-1", amount: String = "S/ 300.00", note: String = ""): LoanPaymentRowUi =
    LoanPaymentRowUi(
        paymentId = id,
        amount = amount,
        methodLabel = "Efectivo",
        readablePaidAt = "15 de agosto de 2026",
        note = note,
    )
