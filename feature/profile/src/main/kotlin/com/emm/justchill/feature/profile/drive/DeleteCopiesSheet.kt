package com.emm.justchill.feature.profile.drive

import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.AskSheet
import com.emm.justchill.core.ui.atoms.AskSheetTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme

@Composable
internal fun DeleteCopiesSheet(deletion: DriveCopyDeletion, onIntent: (DriveCopyIntent) -> Unit) {
    AskSheet(
        title = deletion.title(),
        text = WHAT_DELETING_DOES,
        confirmLabel = "Borrar mis copias",
        onConfirm = { onIntent(DriveCopyIntent.DeletionConfirmed) },
        dismissLabel = "Cancelar",
        onDismiss = { onIntent(DriveCopyIntent.DeletionDismissed) },
        tone = AskSheetTone.Danger,
        isInFlight = deletion.isRunning,
        failure = deletion.failure,
    )
}

@PreviewAtom
@Composable
private fun DeleteCopiesSheetPreview() {
    EmmTheme { DeleteCopiesSheet(deletion = DriveCopyDeletion(copyCount = 12), onIntent = {}) }
}
