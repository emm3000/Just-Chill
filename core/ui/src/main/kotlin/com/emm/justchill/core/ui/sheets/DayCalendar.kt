package com.emm.justchill.core.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import kotlinx.datetime.LocalDate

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
    val weekHeight: Dp = LocalEmmSpacing.current.s12

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = LocalEmmSpacing.current.s3)) {
        MonthSteps(
            month = month,
            hasNext = month < lastMonth,
            onPrevious = { onOpenMonth(month.previous()) },
            onNext = { onOpenMonth(month.next()) },
        )
        MonthGrid(month = month, weekHeight = weekHeight) { date: LocalDate ->
            DayCell(date = date, today = today, isChosen = date == day, onClick = { onPick(date) })
        }
        Spacer(Modifier.height(weekHeight * (WEEKS_OF_THE_LONGEST_MONTH - month.weeks().size)))
    }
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
