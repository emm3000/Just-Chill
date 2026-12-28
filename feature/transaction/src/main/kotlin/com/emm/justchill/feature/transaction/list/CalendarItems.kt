package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.monthYearLabel
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.atoms.SectionLevel
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

private val WEEKDAY_INITIALS: List<String> = listOf("L", "M", "M", "J", "V", "S", "D")

internal fun LazyListScope.calendarItems(
    months: List<CalendarMonth>,
    isMonthNamed: Boolean,
    onOpen: (CalendarDayKey) -> Unit,
) {
    months.forEach { month: CalendarMonth ->
        val key: String = "calendar-${month.month.startInclusiveDay()}"
        if (isMonthNamed) {
            item(key = "$key-name", contentType = "calendar-month") { CalendarMonthName(month.month) }
        }
        item(key = "$key-weekdays", contentType = "calendar-weekdays") { WeekdayInitials() }
        itemsIndexed(
            items = month.weeks,
            key = { index: Int, _ -> "$key-week-$index" },
            contentType = { _, _ -> "calendar-week" },
        ) { _, week: List<LocalDate?> ->
            CalendarWeek(week = week, month = month, isMonthNamed = isMonthNamed, onOpen = onOpen)
        }
    }
}

@Composable
private fun CalendarMonthName(month: YearMonth) {
    SectionHeader(
        title = month.monthYearLabel(),
        level = SectionLevel.Group,
        column = LocalEmmSpacing.current.s6,
        modifier = Modifier.padding(top = LocalEmmSpacing.current.s2),
    )
}

@Composable
private fun WeekdayInitials() {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {}
            .padding(start = spacing.s3, end = spacing.s3, top = spacing.s3, bottom = spacing.s1),
    ) {
        WEEKDAY_INITIALS.forEach { initial: String ->
            Text(
                text = initial,
                style = LocalEmmType.current.caption,
                color = LocalEmmColors.current.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CalendarWeek(
    week: List<LocalDate?>,
    month: CalendarMonth,
    isMonthNamed: Boolean,
    onOpen: (CalendarDayKey) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = LocalEmmSpacing.current.s3)) {
        week.forEach { date: LocalDate? ->
            CalendarCell(
                date = date,
                month = month,
                isMonthNamed = isMonthNamed,
                onOpen = onOpen,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@PreviewAtom
@Composable
private fun CalendarWeekPreview() {
    val month = YearMonth(2026, Month.AUGUST)
    val today = LocalDate(2026, Month.AUGUST, 6)
    val spendDay = CalendarDay(
        movements = DayGroup(LocalDate(2026, Month.AUGUST, 4), today, emptyList(), Money(27_006L)),
        income = null,
    )
    val incomeDay = CalendarDay(
        movements = DayGroup(LocalDate(2026, Month.AUGUST, 5), today, emptyList()),
        income = Money(320_000L),
    )
    val calendar = CalendarMonth(
        month = month,
        today = today,
        weeks = month.weeksFromMonday(),
        days = listOf(spendDay, incomeDay).associateBy { day: CalendarDay -> day.movements.date },
    )
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            WeekdayInitials()
            calendar.weeks.take(2).forEach { week: List<LocalDate?> ->
                CalendarWeek(week = week, month = calendar, isMonthNamed = false, onOpen = {})
            }
        }
    }
}
