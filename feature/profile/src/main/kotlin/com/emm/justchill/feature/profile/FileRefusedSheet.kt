package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import com.emm.justchill.core.domain.shared.backup.CopyOrigin
import com.emm.justchill.core.ui.atoms.AskSheet
import com.emm.justchill.core.ui.atoms.AskSheetTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme

@Composable
internal fun FileRefusedSheet(
    reason: RefusedFile,
    origin: CopyOrigin,
    onChooseAnother: () -> Unit,
    onUpdateApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isAppBehind: Boolean = reason == RefusedFile.FromANewerApp
    AskSheet(
        title = reason.title(),
        text = reason.explanation(),
        confirmLabel = if (isAppBehind) "Actualizar JustChill" else origin.anotherLabel(),
        onConfirm = if (isAppBehind) onUpdateApp else onChooseAnother,
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
        tone = AskSheetTone.Main,
    )
}

private fun CopyOrigin.anotherLabel(): String = when (this) {
    CopyOrigin.File -> "Elegir otro archivo"
    CopyOrigin.Drive -> "Elegir otra copia"
}

@PreviewAtom
@Composable
private fun FileRefusedSheetPreview() {
    EmmTheme {
        FileRefusedSheet(
            reason = RefusedFile.NotACopy,
            origin = CopyOrigin.File,
            onChooseAnother = {},
            onUpdateApp = {},
            onDismiss = {},
        )
    }
}
