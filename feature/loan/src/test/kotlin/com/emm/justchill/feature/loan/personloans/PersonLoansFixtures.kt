package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.feature.loan.FailedRead
import com.emm.justchill.feature.loan.today
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.atTime

private val noon: LocalTime = LocalTime(hour = 12, minute = 0)

fun december(day: Int): LocalDate = LocalDate(2026, Month.DECEMBER, day)

fun november(day: Int): LocalDate = LocalDate(2026, Month.NOVEMBER, day)

val concertTickets: LoanWithPayments = lent(
    id = "concert",
    cents = 18_000L,
    on = november(22),
    note = "Entradas al concierto",
    payments = listOf(5_500L to december(20)),
)

val birthdayLunch: LoanWithPayments =
    lent(id = "lunch", cents = 12_000L, on = december(12), note = "Almuerzo de cumpleaños")

val airportTaxi: LoanWithPayments =
    borrowed(id = "taxi", cents = 4_000L, on = december(14), note = "Taxi al aeropuerto")

val paidSneakers: LoanWithPayments = lent(
    id = "sneakers",
    cents = 15_000L,
    on = december(2),
    note = "Zapatillas",
    payments = listOf(15_000L to december(20)),
)

fun lent(
    id: String,
    cents: Long,
    on: LocalDate,
    note: String = "",
    payments: List<Pair<Long, LocalDate>> = emptyList(),
): LoanWithPayments = loanWithPayments(id, LoanDirection.Lent, cents, on, note, payments)

fun borrowed(
    id: String,
    cents: Long,
    on: LocalDate,
    note: String = "",
    payments: List<Pair<Long, LocalDate>> = emptyList(),
): LoanWithPayments = loanWithPayments(id, LoanDirection.Borrowed, cents, on, note, payments)

fun LoanWithPayments.changeLoan(change: Loan.() -> Loan): LoanWithPayments =
    copy(balance = balance.copy(loan = balance.loan.change()))

fun personState(
    vararg loans: LoanWithPayments,
    direction: LoanDirection = LoanDirection.Lent,
    failedRead: FailedRead? = null,
): PersonLoansUiState = PersonLoansUiState(
    personName = "Ana Torres",
    direction = direction,
    today = today,
    loans = loans.toList(),
    failedRead = failedRead,
)

@Suppress("LongParameterList")
private fun loanWithPayments(
    id: String,
    direction: LoanDirection,
    cents: Long,
    on: LocalDate,
    note: String,
    payments: List<Pair<Long, LocalDate>>,
): LoanWithPayments = LoanWithPayments(
    balance = LoanBalance(
        loan = Loan(
            id = LoanId(id),
            personName = "Ana Torres",
            personKey = personKey("Ana Torres"),
            principal = Money(cents),
            interestBps = 0,
            totalDue = Money(cents),
            note = note,
            lentAt = on.atTime(noon),
            direction = direction,
        ),
        paidSoFar = Money(payments.sumOf { (paid: Long, _: LocalDate) -> paid }),
    ),
    payments = payments.mapIndexed { index: Int, (paid: Long, paidOn: LocalDate) ->
        LoanPayment(
            id = LoanPaymentId("$id-$index"),
            loanId = LoanId(id),
            amount = Money(paid),
            method = PaymentMethod.Cash,
            paidAt = paidOn.atTime(noon),
            note = "",
        )
    },
)
