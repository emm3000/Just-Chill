package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme

const val BACKUP_DESTINATION_DISCLOSURE: String =
    "Tu respaldo va a llevar TODO lo que hay en este teléfono a esta cuenta, incluso lo que " +
        "registraste con otra cuenta: cerrar sesión no borra nada de acá."

const val BACKUP_DESTINATION_DISCLOSURE_ACTION: String = "Entendido, respaldar"

@Composable
internal fun BackupSheet(
    state: ProfileUiState,
    onAcknowledgeDestinationClick: () -> Unit,
    onBackUpNowClick: () -> Unit,
    onVerifyClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    ProfileSheet(title = state.backupText.title, paragraphs = state.backupSheetParagraphs, onDismiss = onDismiss) {
        if (state.showsBackupDestinationDisclosure) {
            MainButton(label = BACKUP_DESTINATION_DISCLOSURE_ACTION, onClick = onAcknowledgeDestinationClick)
        }
        NeutralButton(
            label = "Hacer una copia ahora",
            onClick = onBackUpNowClick,
            state = if (state.canBackUpNow) ButtonState.Enabled else ButtonState.Disabled,
        )
        QuietButton(
            label = "Verificar respaldo",
            onClick = onVerifyClick,
            isEnabled = state.cloudBackupActionsEnabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@PreviewAtom
@Composable
private fun BackupSheetPreview() {
    EmmTheme {
        BackupSheet(
            state = ProfileUiState(
                session = SessionUiState.SignedIn("qa@example.com"),
                backupRow = BackupRowUi.DisclosurePending,
                isCloudBackupAvailable = true,
            ),
            onAcknowledgeDestinationClick = {},
            onBackUpNowClick = {},
            onVerifyClick = {},
            onDismiss = {},
        )
    }
}
