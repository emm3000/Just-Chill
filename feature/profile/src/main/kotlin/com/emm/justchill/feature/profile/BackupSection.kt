package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun BackupSection(state: ProfileUiState, onSignInClick: () -> Unit, snapshotActions: SnapshotBackupActions) {
    ProfileSection(title = "Respaldo") {
        if (state.showsBackupDestinationDisclosure) {
            BackupDestinationDisclosure(onAcknowledge = snapshotActions.onAcknowledgeDestination)
        }
        if (state.showsSignInRow) {
            ProfileRow(
                icon = Icons.Outlined.Shield,
                label = "Iniciar sesión",
                meta = "Respalda tus datos en la nube",
                isNavigable = true,
                onClick = onSignInClick,
            )
        }
        ProfileRow(
            icon = Icons.Outlined.CloudUpload,
            label = "Respaldar ahora",
            meta = state.backUpNowMeta,
            enabled = state.canBackUpNow,
            busy = state.isBackingUp,
            onClick = snapshotActions.onBackUpNow,
        )
        ProfileRow(
            icon = Icons.Outlined.CloudSync,
            label = "Verificar respaldo",
            meta = state.verifyBackupMeta,
            enabled = state.cloudBackupActionsEnabled,
            busy = state.isVerifyingBackup,
            onClick = snapshotActions.onVerify,
        )
    }
}

@Composable
private fun BackupDestinationDisclosure(onAcknowledge: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    Text(
        text = BACKUP_DESTINATION_DISCLOSURE,
        style = LocalEmmType.current.bodyM,
        color = LocalEmmColors.current.textSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = spacing.s4, end = spacing.s4, bottom = spacing.s3),
    )
    ProfileRow(
        icon = Icons.Outlined.CloudDone,
        label = BACKUP_DESTINATION_DISCLOSURE_ACTION,
        onClick = onAcknowledge,
    )
}
