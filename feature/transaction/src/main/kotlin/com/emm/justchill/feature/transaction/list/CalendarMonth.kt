package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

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
    val dates: List<LocalDate> = dates()
    val blanksBefore: List<LocalDate?> = List(dates.first().dayOfWeek.isoDayNumber - 1) { null }
    return (blanksBefore + dates)
        .chunked(DAYS_IN_WEEK)
        .map { week: List<LocalDate?> -> week + List(DAYS_IN_WEEK - week.size) { null } }
}
