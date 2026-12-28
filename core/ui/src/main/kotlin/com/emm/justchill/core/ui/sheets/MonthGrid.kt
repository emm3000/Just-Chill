package com.emm.justchill.core.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import kotlinx.datetime.LocalDate

private val WeekdayInitials: List<String> = listOf("L", "M", "M", "J", "V", "S", "D")

@Composable
fun MonthGrid(month: YearMonth, weekHeight: Dp, modifier: Modifier = Modifier, day: @Composable (LocalDate) -> Unit) {
    Column(modifier = modifier) {
        WeekdayInitialsRow()
        month.weeks().forEach { week: List<LocalDate?> ->
            Row {
                week.forEach { date: LocalDate? ->
                    Box(modifier = Modifier.weight(1f).height(weekHeight)) {
                        if (date != null) day(date)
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

@PreviewAtom
@Composable
private fun MonthGridPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            MonthGrid(
                month = YearMonth.of(LocalDate.parse("2026-12-22")),
                weekHeight = LocalEmmSpacing.current.s12,
            ) { date: LocalDate ->
                DayCell(date = date, today = LocalDate.parse("2026-12-27"), isChosen = false, onClick = {})
            }
        }
    }
}
