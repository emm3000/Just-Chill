package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.format.monthAbbrevLabel
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.presentation.format.monthYearLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

internal const val CALENDAR_HINT: String = "Debajo de cada día, lo que gastaste. Toca uno para ir a él."

internal fun YearMonth.pageTitle(currentMonth: YearMonth): String =
    if (year == currentMonth.year) monthLabel() else monthYearLabel()

internal fun YearMonth.chipLabel(currentMonth: YearMonth): String =
    if (year == currentMonth.year) monthAbbrevLabel() else "${monthAbbrevLabel()} $year"

internal fun LocalDate.spokenDay(noted: MonthDayUi?, today: LocalDate): String {
    val weekday: String = SpanishDateFormat.fullWeekday(dayOfWeek.isoDayNumber)
    val name: String = "$weekday $day de ${SpanishDateFormat.fullMonth(month)}"
    val nameWithToday: String = if (this == today) "Hoy, $name" else name
    val whatItHolds: String? = when {
        noted != null -> noted.spend.spokenSpend()
        this > today -> null
        else -> "nada anotado"
    }
    return listOfNotNull(nameWithToday, whatItHolds).joinToString()
}

private fun Money?.spokenSpend(): String =
    if (this == null) "no gastaste nada" else "gastaste ${formatNeutral(format())}"
