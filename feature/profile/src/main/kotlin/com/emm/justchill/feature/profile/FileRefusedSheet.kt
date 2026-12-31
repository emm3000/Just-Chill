package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import com.emm.justchill.core.domain.shared.backup.CopySource
import com.emm.justchill.core.ui.atoms.AskSheet
import com.emm.justchill.core.ui.atoms.AskSheetTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme

@Composable
internal fun FileRefusedSheet(
    reason: RefusedFile,
    source: CopySource,
    onChooseAnother: () -> Unit,
    onUpdateApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isAppBehind: Boolean = reason == RefusedFile.FromANewerApp
    AskSheet(
        title = reason.title(),
        text = reason.explanation(),
        confirmLabel = if (isAppBehind) "Actualizar JustChill" else source.anotherLabel(),
        onConfirm = if (isAppBehind) onUpdateApp else onChooseAnother,
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
        tone = AskSheetTone.Main,
    )
}

private fun CopySource.anotherLabel(): String = when (this) {
    CopySource.File -> "Elegir otro archivo"
    CopySource.Drive -> "Elegir otra copia"
}

@PreviewAtom
@Composable
private fun FileRefusedSheetPreview() {
    EmmTheme {
        FileRefusedSheet(
            reason = RefusedFile.NotACopy,
            source = CopySource.File,
            onChooseAnother = {},
            onUpdateApp = {},
            onDismiss = {},
        )
    }
}
