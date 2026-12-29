package com.emm.justchill.core.ui.sheets

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.emm.justchill.core.presentation.note.MAX_NOTE_CHARS
import com.emm.justchill.core.presentation.note.canChangeNote
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.MainButtonGround
import com.emm.justchill.core.ui.atoms.TypedText
import com.emm.justchill.core.ui.atoms.rememberTypedText
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun NoteSheet(
    recordId: String,
    note: String,
    isSaving: Boolean,
    onNoteChange: (String) -> Unit,
    onClose: (String) -> Unit,
    modifier: Modifier = Modifier,
    rewriteCount: Int = 0,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    var isSomethingLeftOut: Boolean by remember { mutableStateOf(false) }
    val typed: TypedText = rememberTypedText(
        recordId = recordId,
        startingText = note,
        onTextChange = { text: String ->
            isSomethingLeftOut = false
            onNoteChange(text)
        },
        canChange = { from: String, to: String -> !isSaving && canChangeNote(from, to) },
        onRefuse = { refused: String -> isSomethingLeftOut = refused.length > MAX_NOTE_CHARS },
        rewriteCount = rewriteCount,
    )
    val closeWithTheNote: () -> Unit = { onClose(typed.text) }

    EmmSheet(onDismissRequest = closeWithTheNote, modifier = modifier) {
        SheetTitle(text = "Nota")
        NoteInput(
            typed = typed,
            isSomethingLeftOut = isSomethingLeftOut,
            onDone = closeWithTheNote,
            focusRequester = rememberFocusOnceTheSheetIsUp(),
            modifier = Modifier.weight(1f, fill = false).padding(horizontal = spacing.s5),
        )
        MainButton(
            label = "Listo",
            onClick = closeWithTheNote,
            ground = MainButtonGround.TextPrimary,
            modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s3, bottom = spacing.s4),
        )
    }
}

@PreviewAtom
@Composable
private fun NoteSheetPreview() {
    EmmTheme {
        NoteSheet(recordId = "", note = "Menú con Ana", isSaving = false, onNoteChange = {}, onClose = {})
    }
}
