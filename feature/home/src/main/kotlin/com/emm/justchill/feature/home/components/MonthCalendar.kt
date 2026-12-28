package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.sheets.MonthGrid
import com.emm.justchill.core.ui.sheets.WEEKS_OF_THE_LONGEST_MONTH
import com.emm.justchill.core.ui.sheets.weeks
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.MonthDayUi
import kotlinx.datetime.LocalDate

private val ShortestWeek: Dp = 58.dp

@Composable
internal fun MonthCalendar(
    month: YearMonth,
    today: LocalDate,
    days: List<MonthDayUi>,
    foot: String,
    onPickDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val weekHeight: Dp = weekHeight()
    val daysByDate: Map<LocalDate, MonthDayUi> = days.associateBy(MonthDayUi::date)

    Column(modifier = modifier.fillMaxWidth()) {
        MonthGrid(
            month = month,
            weekHeight = weekHeight,
            modifier = Modifier.padding(horizontal = spacing.s3),
        ) { date: LocalDate ->
            CalendarDay(date = date, noted = daysByDate[date], today = today, onPick = { onPickDay(date) })
        }
        Text(
            text = foot,
            style = LocalEmmType.current.bodyM,
            color = LocalEmmColors.current.textSecondary,
            modifier = Modifier.padding(start = spacing.s5, top = spacing.s2, end = spacing.s5, bottom = spacing.s4),
        )
        Spacer(Modifier.height(weekHeight * (WEEKS_OF_THE_LONGEST_MONTH - month.weeks().size)))
    }
}

@Composable
private fun weekHeight(): Dp {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current
    val numberAndSpend: Dp =
        with(LocalDensity.current) { type.titleM.lineHeight.toDp() + type.labelM.lineHeight.toDp() }
    return maxOf(ShortestWeek, numberAndSpend + spacing.s2)
}
