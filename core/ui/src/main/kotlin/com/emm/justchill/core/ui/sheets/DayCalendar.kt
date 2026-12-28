package com.emm.justchill.core.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

private const val DAYS_IN_WEEK: Int = 7

private const val CELLS_OF_THE_LONGEST_MONTH: Int = 42

private val WeekdayInitials: List<String> = listOf("L", "M", "M", "J", "V", "S", "D")

@Composable
internal fun DayCalendar(
    day: LocalDate,
    today: LocalDate,
    openedMonth: YearMonth,
    onOpenMonth: (YearMonth) -> Unit,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lastMonth: YearMonth = YearMonth.of(today)
    val month: YearMonth = minOf(openedMonth, lastMonth)

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = LocalEmmSpacing.current.s3)) {
        MonthSteps(
            month = month,
            hasNext = month < lastMonth,
            onPrevious = { onOpenMonth(month.previous()) },
            onNext = { onOpenMonth(month.next()) },
        )
        WeekdayInitialsRow()
        month.weeks().forEach { week: List<LocalDate?> ->
            Row {
                week.forEach { date: LocalDate? ->
                    Box(modifier = Modifier.weight(1f).height(LocalEmmSpacing.current.s12)) {
                        if (date != null) {
                            DayCell(date = date, today = today, isChosen = date == day, onClick = { onPick(date) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayInitialsRow() {
    Row(modifier = Modifier.padding(vertical = LocalEmmSpacing.current.s1)) {
        WeekdayInitials.forEach { initial: String ->
            Text(
                text = initial,
                style = LocalEmmType.current.labelM,
                color = LocalEmmColors.current.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).semantics { hideFromAccessibility() },
            )
        }
    }
}

private fun YearMonth.weeks(): List<List<LocalDate?>> {
    val dates: List<LocalDate> = dates()
    val daysBefore: Int = dates.first().dayOfWeek.isoDayNumber - 1
    val cells: List<LocalDate?> =
        List(CELLS_OF_THE_LONGEST_MONTH) { cell: Int -> dates.getOrNull(cell - daysBefore) }
    return cells.chunked(DAYS_IN_WEEK)
}

@PreviewAtom
@Composable
private fun DayCalendarPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            DayCalendar(
                day = LocalDate.parse("2026-12-22"),
                today = LocalDate.parse("2026-12-27"),
                openedMonth = YearMonth.of(LocalDate.parse("2026-12-22")),
                onOpenMonth = {},
                onPick = {},
            )
        }
    }
}
