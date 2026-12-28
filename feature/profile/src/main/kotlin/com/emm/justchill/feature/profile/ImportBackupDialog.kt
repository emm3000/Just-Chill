package com.emm.justchill.feature.profile

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.ui.atoms.EmmDialog
import com.emm.justchill.core.ui.atoms.IconBtnTone
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType

internal const val IMPORT_WARNING: String =
    "Tus movimientos, categorías y cuentas quedan tal cual el archivo. " +
        "Lo que no esté ahí se borra. No se puede deshacer."

@Composable
internal fun ImportBackupDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    EmmDialog(
        title = "¿Reemplazar todo con el respaldo?",
        confirmLabel = "Reemplazar",
        onConfirm = onConfirm,
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
        confirmTone = IconBtnTone.Danger,
        content = {
            Text(
                text = IMPORT_WARNING,
                style = LocalEmmType.current.bodyM,
                color = LocalEmmColors.current.textSecondary,
            )
        },
    )
}

@Preview
@Composable
private fun ImportBackupDialogPreview() {
    EmmTheme {
        ImportBackupDialog(onConfirm = {}, onDismiss = {})
    }
}
