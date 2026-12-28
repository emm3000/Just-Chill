package com.emm.justchill.feature.profile.identity

import androidx.compose.runtime.Composable
import com.emm.justchill.core.ui.atoms.AskSheet
import com.emm.justchill.core.ui.atoms.AskSheetTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme

@Composable
internal fun IdentityDeleteSheet(
    deletion: IdentityOperation.Deletion,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AskSheet(
        title = "¿Eliminar tu cuenta y tus copias?",
        text = "Se borran de la nube y no se pueden recuperar. Lo que tienes en este teléfono se queda aquí.",
        confirmLabel = "Eliminar mi cuenta",
        onConfirm = onConfirm,
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
        tone = AskSheetTone.Danger,
        isInFlight = deletion.isRunning,
        failure = deletion.failure,
        failureCount = deletion.failureCount,
    )
}

@PreviewAtom
@Composable
private fun IdentityDeleteSheetPreview() {
    EmmTheme {
        IdentityDeleteSheet(deletion = IdentityOperation.Deletion(), onConfirm = {}, onDismiss = {})
    }
}
