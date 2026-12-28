package com.emm.justchill.feature.loan.addloan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

private const val EMPTY_NOTE: String = "Nota"
private const val NO_INTEREST: String = "Interés"

@Composable
internal fun AddLoanOptionsRow(
    state: AddLoanUiState,
    onRequestSheet: (AddLoanSheet) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasNote: Boolean = state.note.isNotBlank()
    val noteLabel: String = if (hasNote) state.note else EMPTY_NOTE
    val percent: String? = state.interest.percentLabel

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val fit: AddLoanOptionsFit = rememberOptionsFit(
            rowWidth = constraints.maxWidth,
            day = state.dateLabel,
            note = noteLabel,
            interest = percent ?: NO_INTEREST,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2)) {
            OptionChip(
                label = state.dateLabel,
                spokenLabel = "Cuándo: ${state.dateLabel.replaceFirstChar(Char::lowercase)}",
                spokenAction = "Cambiar el día",
                icon = Icons.Rounded.CalendarToday,
                width = fit.day,
                hasDrawing = fit.hasDrawings,
                onClick = { onRequestSheet(AddLoanSheet.Day) },
            )
            OptionChip(
                label = noteLabel,
                spokenLabel = if (hasNote) "Nota: ${state.note}" else "Agregar una nota",
                spokenAction = if (hasNote) "Cambiar la nota" else null,
                icon = Icons.Rounded.EditNote,
                width = fit.note,
                hasDrawing = fit.hasDrawings,
                onClick = { onRequestSheet(AddLoanSheet.Note) },
            )
            OptionChip(
                label = percent ?: NO_INTEREST,
                spokenLabel = if (percent == null) "Agregar interés" else "Interés: $percent",
                spokenAction = if (percent == null) null else "Cambiar el interés",
                icon = Icons.Rounded.Percent,
                width = fit.interest,
                hasDrawing = fit.hasDrawings,
                onClick = { onRequestSheet(AddLoanSheet.Interest) },
            )
        }
    }
}

@Composable
private fun rememberOptionsFit(rowWidth: Int, day: String, note: String, interest: String): AddLoanOptionsFit {
    val text: ChipTextRoom = rememberChipTextRoom()
    val drawingSize: Dp = LocalEmmSpacing.current.s5
    val gap: Int = with(LocalDensity.current) { LocalEmmSpacing.current.s2.roundToPx() }

    fun widths(drawing: Dp?): AddLoanOptionsFit = AddLoanOptionsFit(
        day = text.widthOf(day, drawing),
        note = text.widthOf(note, drawing),
        interest = text.widthOf(interest, drawing),
        hasDrawings = drawing != null,
    )
    return fitAddLoanOptions(
        room = rowWidth - gap * 2,
        drawn = widths(drawingSize),
        plain = widths(null),
        shortestNote = text.widthOf(EMPTY_NOTE, drawingSize = null),
    )
}

@Composable
private fun OptionChip(
    label: String,
    spokenLabel: String,
    spokenAction: String?,
    icon: ImageVector,
    width: Int,
    hasDrawing: Boolean,
    onClick: () -> Unit,
) {
    EmmChip(
        label = label,
        onClick = onClick,
        spokenLabel = spokenLabel,
        spokenAction = spokenAction,
        maxLines = 1,
        modifier = Modifier.widthIn(max = with(LocalDensity.current) { width.toDp() }),
        leading = if (hasDrawing) ({ OptionIcon(icon) }) else null,
    )
}

@Composable
private fun OptionIcon(icon: ImageVector) {
    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(LocalEmmSpacing.current.s5))
}

@PreviewAtom
@Composable
private fun AddLoanOptionsRowPreview() {
    EmmTheme {
        AddLoanOptionsRow(state = populatedAddLoanState(), onRequestSheet = {})
    }
}
