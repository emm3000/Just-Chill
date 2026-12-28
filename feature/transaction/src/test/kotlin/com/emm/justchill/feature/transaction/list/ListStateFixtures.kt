package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.transaction.TransactionUi
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month

internal val FIXTURE_MONTH: YearMonth = YearMonth(2026, Month.MAY)

internal fun monthOf(movements: Int): SeeTransactionsUiState = SeeTransactionsUiState(
    month = FIXTURE_MONTH,
    rowsSubject = RowsSubject.of(FIXTURE_MONTH, TransactionFilter.None),
    days = (movements downTo 1).map(::dayWithOneMovement),
    summary = MonthSummaryUi(income = Money(10_000L), spend = Money(2_500L)),
    movementCount = movements.toLong(),
)

private fun dayWithOneMovement(dayOfMonth: Int): DayGroup {
    val date: LocalDate = LocalDate(FIXTURE_MONTH.year, FIXTURE_MONTH.month, dayOfMonth)
    val movement = TransactionUi(
        transactionId = "movement-$dayOfMonth",
        type = TransactionType.Spend,
        amount = "−S/ 12.00",
        description = "Pan $dayOfMonth",
        occurredAt = LocalDateTime(date, LocalTime(9, 0)),
        categoryName = "Comida",
        categoryColorId = "red",
    )
    return DayGroup(date = date, today = date, transactions = listOf(movement), spendTotal = Money(1_200L))
}
