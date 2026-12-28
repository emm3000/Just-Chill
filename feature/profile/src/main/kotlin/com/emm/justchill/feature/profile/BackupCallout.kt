package com.emm.justchill.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.ui.atoms.Callout
import com.emm.justchill.core.ui.atoms.CalloutTone
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun BackupCallout(state: ProfileUiState, modifier: Modifier = Modifier) {
    val weight: FontWeight = when (state.backupSeverity) {
        BackupRowSeverity.Normal -> FontWeight.W400

        BackupRowSeverity.Warning,
        BackupRowSeverity.Danger,
        -> FontWeight.W600
    }
    Callout(
        icon = state.calloutIcon(),
        text = AnnotatedString(text = state.backupSentence, spanStyle = SpanStyle(fontWeight = weight)),
        tone = CalloutTone.Information,
        modifier = modifier,
    )
}

private fun ProfileUiState.calloutIcon(): ImageVector = when (backupSeverity) {
    BackupRowSeverity.Normal -> if (isCloudBackupAvailable) Icons.Outlined.Cloud else Icons.Outlined.PhoneAndroid
    BackupRowSeverity.Warning -> Icons.Outlined.WarningAmber
    BackupRowSeverity.Danger -> Icons.Outlined.ErrorOutline
}

@PreviewAtom
@Composable
private fun BackupCalloutPreview() {
    val rows: List<BackupRowUi> = listOf(
        BackupRowUi.UpToDate(0),
        BackupRowUi.Stale(4),
        BackupRowUi.Failed(BackupFailureReason.Network, LastSnapshot.None),
    )
    EmmTheme {
        val spacing: EmmSpacing = LocalEmmSpacing.current
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s4),
            modifier = Modifier
                .background(LocalEmmColors.current.bg)
                .padding(spacing.s4),
        ) {
            BackupCallout(state = ProfileUiState())
            rows.forEach { row: BackupRowUi ->
                BackupCallout(
                    state = ProfileUiState(
                        session = SessionUiState.SignedIn("qa@example.com"),
                        backupRow = row,
                        isCloudBackupAvailable = true,
                    ),
                )
            }
        }
    }
}
