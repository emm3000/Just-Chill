package com.emm.justchill.core.ui.sheets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

private val yearMonthSaver: Saver<YearMonth, String> = Saver(
    save = { month: YearMonth -> month.startInclusiveDay() },
    restore = { firstDay: String -> YearMonth.of(LocalDate.parse(firstDay)) },
)

@Composable
fun DaySheet(
    day: LocalDate,
    today: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isCalendarOpen: Boolean by rememberSaveable { mutableStateOf(false) }
    var openedMonth: YearMonth by rememberSaveable(stateSaver = yearMonthSaver) { mutableStateOf(YearMonth.of(day)) }
    val pickAndLeave: (LocalDate) -> Unit = { picked: LocalDate ->
        onPick(picked)
        onDismiss()
    }

    EmmSheet(onDismissRequest = onDismiss, modifier = modifier) {
        SheetTitle(text = "¿Cuándo fue?")
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(bottom = LocalEmmSpacing.current.s4),
        ) {
            if (isCalendarOpen) {
                DayCalendar(
                    day = day,
                    today = today,
                    openedMonth = openedMonth,
                    onOpenMonth = { month: YearMonth -> openedMonth = month },
                    onPick = pickAndLeave,
                )
            } else {
                DayOptions(day = day, today = today, onPick = pickAndLeave, onOtherDay = { isCalendarOpen = true })
            }
        }
    }
}

@Composable
private fun DayOptions(day: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit, onOtherDay: () -> Unit) {
    val yesterday: LocalDate = today.minus(1, DateTimeUnit.DAY)
    val isOtherDay: Boolean = day != today && day != yesterday

    Column(modifier = Modifier.selectableGroup()) {
        DayOption(label = "Hoy", isChosen = day == today, action = LabeledAction("Elegir") { onPick(today) })
        DayOption(label = "Ayer", isChosen = day == yesterday, action = LabeledAction("Elegir") { onPick(yesterday) })
        DayOption(
            label = "Elegir otro día",
            isChosen = isOtherDay,
            action = LabeledAction(label = "Abrir el calendario", onClick = onOtherDay),
            writtenDay = if (isOtherDay) SpanishDateFormat.longDate(day) else null,
        )
    }
}

@Composable
private fun DayOption(label: String, isChosen: Boolean, action: LabeledAction, writtenDay: String? = null) {
    ListRow(
        title = label,
        secondLine = writtenDay,
        end = RowEnd.Check(isSelected = isChosen),
        lead = { IconPlate(icon = Icons.Rounded.CalendarToday) },
        action = action,
    )
}

@PreviewAtom
@Composable
private fun DaySheetPreview() {
    EmmTheme {
        DaySheet(
            day = LocalDate.parse("2026-12-27"),
            today = LocalDate.parse("2026-12-27"),
            onPick = {},
            onDismiss = {},
        )
    }
}
