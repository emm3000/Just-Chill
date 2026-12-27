package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

private const val DAYS_IN_WEEK: Int = 7

data class CalendarMonth(
    val month: YearMonth,
    val today: LocalDate,
    val weeks: List<List<LocalDate?>>,
    val days: Map<LocalDate, CalendarDay>,
) {
    fun isStillToCome(date: LocalDate): Boolean = date > today
}

internal fun List<TransactionWithCategory>.toCalendarMonths(today: LocalDate): List<CalendarMonth> = toCalendarDays(
    today,
)
    .groupBy { day: CalendarDay -> YearMonth.of(day.movements.date) }
    .map { (month: YearMonth, days: List<CalendarDay>) ->
        CalendarMonth(
            month = month,
            today = today,
            weeks = month.weeksFromMonday(),
            days = days.associateBy { day: CalendarDay -> day.movements.date },
        )
    }
    .sortedByDescending(CalendarMonth::month)

private fun List<TransactionWithCategory>.toCalendarDays(today: LocalDate): List<CalendarDay> {
    val incomeCents: Map<LocalDate, Long> = filter { it.type == TransactionType.Income }
        .groupBy { it.occurredAt.date }
        .mapValues { (_, earned: List<TransactionWithCategory>) -> earned.sumOf { it.amount.cents } }
    return toDayGroups(today).map { movements: DayGroup ->
        CalendarDay(movements = movements, income = incomeCents[movements.date]?.let(::Money))
    }
}

internal fun YearMonth.weeksFromMonday(): List<List<LocalDate?>> {
    val first = LocalDate(year, month, 1)
    val blanksBefore: List<LocalDate?> = List(first.dayOfWeek.isoDayNumber - 1) { null }
    val dates: List<LocalDate> = generateSequence(first) { date: LocalDate -> date.plus(1, DateTimeUnit.DAY) }
        .takeWhile { date: LocalDate -> YearMonth.of(date) == this }
        .toList()
    return (blanksBefore + dates)
        .chunked(DAYS_IN_WEEK)
        .map { week: List<LocalDate?> -> week + List(DAYS_IN_WEEK - week.size) { null } }
}
