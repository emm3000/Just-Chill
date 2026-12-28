package com.emm.justchill.feature.loan.editor

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.runtime.Composable
import com.emm.justchill.core.presentation.format.writtenDay
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.LocalDate

@Composable
internal fun EditorRow(label: String, value: String, lead: @Composable () -> Unit, onOpen: () -> Unit) {
    ListRow(
        title = value,
        labelAbove = label,
        end = RowEnd.Chevron,
        lead = lead,
        action = LabeledAction(label = "Cambiar", onClick = onOpen),
    )
}

@Composable
internal fun DayRow(date: LocalDate, today: LocalDate, onOpen: () -> Unit) {
    EditorRow(
        label = "Cuándo",
        value = date.writtenDay(today),
        lead = { IconPlate(icon = Icons.Rounded.CalendarToday) },
        onOpen = onOpen,
    )
}

@Composable
internal fun NoteRow(note: String, onOpen: () -> Unit) {
    EditorRow(
        label = "Nota",
        value = note.ifBlank { "Sin nota" },
        lead = { IconPlate(icon = Icons.Rounded.EditNote) },
        onOpen = onOpen,
    )
}

@PreviewAtom
@Composable
private fun EditorRowPreview() {
    EmmTheme { NoteRow(note = "Entradas al concierto", onOpen = {}) }
}
