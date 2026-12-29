package com.emm.justchill.feature.profile.identity

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun IdentityScreen(
    state: IdentityUiState,
    onBack: () -> Unit,
    onIntent: (IdentityIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = state.isBusy) {}

    if (state.operation is IdentityOperation.Deletion) {
        IdentityDeleteSheet(
            deletion = state.operation,
            isCloudBackupAvailable = state.isCloudBackupAvailable,
            onConfirm = { onIntent(IdentityIntent.DeleteConfirmed) },
            onDismiss = { onIntent(IdentityIntent.DeleteDismissed) },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LocalEmmColors.current.bg)
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(title = "Tu cuenta", exit = HeaderExit.Back { if (!state.isBusy) onBack() })
        ListRow(
            title = state.session.identityLabel,
            secondLine = identityPurposeLine(state.isCloudBackupAvailable),
            end = RowEnd.Bare,
            lead = { IconPlate(icon = Icons.Rounded.Mail) },
        )
        ListRow(
            title = "Cerrar sesión",
            secondLine = state.signOutLine,
            end = RowEnd.Bare,
            lead = { IconPlate(icon = Icons.AutoMirrored.Rounded.Logout) },
            action = LabeledAction(label = "Cerrar sesión", onClick = { onIntent(IdentityIntent.SignOutClicked) }),
            modifier = Modifier.padding(top = LocalEmmSpacing.current.s3),
        )
        ListRow(
            title = "Eliminar mi cuenta",
            secondLine = identityDeletionLine(state.isCloudBackupAvailable),
            isDanger = true,
            end = RowEnd.Bare,
            lead = { IconPlate(icon = Icons.Rounded.DeleteOutline, tint = LocalEmmColors.current.danger) },
            action = LabeledAction(label = "Eliminar", onClick = { onIntent(IdentityIntent.DeleteClicked) }),
        )
    }
}

@Preview
@Composable
private fun IdentityScreenPreview() {
    EmmTheme {
        IdentityScreen(
            state = IdentityUiState(session = SessionUiState.SignedIn("ana@example.com")),
            onBack = {},
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun IdentityScreenLightPreview() {
    EmmTheme(isDark = false) {
        IdentityScreen(
            state = IdentityUiState(
                session = SessionUiState.SignedIn("ana@example.com"),
                isCloudBackupAvailable = true,
            ),
            onBack = {},
            onIntent = {},
        )
    }
}
