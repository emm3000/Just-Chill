package com.emm.justchill.core.ui.sheets

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.MainButtonGround
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun NoteSheet(note: String, onNoteChange: (String) -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    EmmSheet(onDismissRequest = onDismiss, modifier = modifier) {
        SheetTitle(text = "Nota")
        NoteInput(
            note = note,
            onNoteChange = onNoteChange,
            onDone = onDismiss,
            focusRequester = rememberFocusOnceTheSheetIsUp(),
            modifier = Modifier.weight(1f, fill = false).padding(horizontal = spacing.s5),
        )
        MainButton(
            label = "Listo",
            onClick = onDismiss,
            ground = MainButtonGround.TextPrimary,
            modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s3, bottom = spacing.s4),
        )
    }
}

@PreviewAtom
@Composable
private fun NoteSheetPreview() {
    EmmTheme {
        NoteSheet(note = "Menú con Ana", onNoteChange = {}, onDismiss = {})
    }
}
