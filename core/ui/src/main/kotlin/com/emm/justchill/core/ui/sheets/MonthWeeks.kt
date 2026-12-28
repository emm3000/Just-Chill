package com.emm.justchill.core.ui.sheets

import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

private const val DAYS_IN_WEEK: Int = 7

const val WEEKS_OF_THE_LONGEST_MONTH: Int = 6

fun YearMonth.weeks(): List<List<LocalDate?>> {
    val dates: List<LocalDate?> = dates()
    val daysBefore: Int = dates().first().dayOfWeek.isoDayNumber - 1
    val cells: List<LocalDate?> = List(daysBefore) { null } + dates
    return cells.chunked(DAYS_IN_WEEK) { week: List<LocalDate?> -> List(DAYS_IN_WEEK, week::getOrNull) }
}
