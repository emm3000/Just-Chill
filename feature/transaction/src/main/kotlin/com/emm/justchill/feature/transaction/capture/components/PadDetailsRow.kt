package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.chips.ChipTextMeasurer
import com.emm.justchill.core.ui.chips.rememberChipTextMeasurer
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.accountoptions.icon
import com.emm.justchill.feature.transaction.capture.AddTransactionSheet
import com.emm.justchill.feature.transaction.capture.AddTransactionUiState
import com.emm.justchill.feature.transaction.capture.populatedCaptureState

private const val EMPTY_NOTE: String = "Nota"
private const val NEW_ACCOUNT: String = "Crear cuenta"

@Composable
internal fun PadDetailsRow(
    state: AddTransactionUiState,
    onRequestSheet: (AddTransactionSheet) -> Unit,
    onAddNewAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val account: Account? = state.accountSelected
    val accountLabel: String = account?.name ?: NEW_ACCOUNT
    val noteLabel: String = state.note.ifBlank { EMPTY_NOTE }
    // Only "Crear cuenta" opens a page beside the day and the note, and their sheet must not stay open under it.
    // With an account they are not guarded: a tap while the pad is still coming in must count.
    val openDays: () -> Unit = { onRequestSheet(AddTransactionSheet.Day) }
    val openNote: () -> Unit = { onRequestSheet(AddTransactionSheet.Note) }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val fit: PadDetailsFit = rememberDetailsFit(constraints.maxWidth, accountLabel, state.dateLabel, noteLabel)
        Row(horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2)) {
            DetailChip(
                label = accountLabel,
                spokenLabel = if (account == null) NEW_ACCOUNT else "Con qué: $accountLabel",
                spokenAction = if (account == null) null else "Cambiar con qué",
                icon = account?.type?.icon ?: Icons.Rounded.Add,
                width = fit.account,
                hasDrawing = fit.hasDrawings,
                maxLines = 1,
                onClick = { if (account == null) onAddNewAccount() else onRequestSheet(AddTransactionSheet.Account) },
            )
            DetailChip(
                label = state.dateLabel,
                spokenLabel = "Cuándo: ${state.dateLabel.replaceFirstChar(Char::lowercase)}",
                spokenAction = "Cambiar el día",
                icon = Icons.Rounded.CalendarToday,
                width = fit.day,
                hasDrawing = fit.hasDrawings,
                onClick = if (account == null) dropUnlessResumed { openDays() } else openDays,
            )
            DetailChip(
                label = noteLabel,
                spokenLabel = if (state.note.isBlank()) "Agregar una nota" else "Nota: ${state.note}",
                spokenAction = if (state.note.isBlank()) null else "Cambiar la nota",
                icon = Icons.Rounded.EditNote,
                width = fit.note,
                hasDrawing = fit.hasDrawings,
                maxLines = 1,
                onClick = if (account == null) dropUnlessResumed { openNote() } else openNote,
            )
        }
    }
}

@Composable
private fun rememberDetailsFit(rowWidth: Int, account: String, day: String, note: String): PadDetailsFit {
    val text: ChipTextMeasurer = rememberChipTextMeasurer()
    val drawingSize: Dp = LocalEmmSpacing.current.s5
    val gap: Int = with(LocalDensity.current) { LocalEmmSpacing.current.s2.roundToPx() }

    fun widths(drawing: Dp?): PadDetailsFit = PadDetailsFit(
        account = text.widthOf(account, drawing),
        day = text.widthOf(day, drawing),
        note = text.widthOf(note, drawing),
        hasDrawings = drawing != null,
    )
    return fitPadDetails(
        room = rowWidth - gap * 2,
        drawn = widths(drawingSize),
        plain = widths(null),
        shortestNote = text.widthOf(EMPTY_NOTE, drawingSize = null),
    )
}

@Composable
private fun DetailChip(
    label: String,
    spokenLabel: String,
    spokenAction: String?,
    icon: ImageVector,
    width: Int,
    hasDrawing: Boolean,
    onClick: () -> Unit,
    maxLines: Int = 2,
) {
    EmmChip(
        label = label,
        onClick = onClick,
        spokenLabel = spokenLabel,
        spokenAction = spokenAction,
        maxLines = maxLines,
        modifier = Modifier.widthIn(max = with(LocalDensity.current) { width.toDp() }),
        leading = if (hasDrawing) ({ DetailIcon(icon) }) else null,
    )
}

@Composable
private fun DetailIcon(icon: ImageVector) {
    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(LocalEmmSpacing.current.s5))
}

@PreviewAtom
@Composable
private fun PadDetailsRowPreview() {
    EmmTheme {
        PadDetailsRow(state = populatedCaptureState(), onRequestSheet = {}, onAddNewAccount = {})
    }
}
