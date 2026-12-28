package com.emm.justchill.feature.profile

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.transaction.TransactionsCsvScope
import com.emm.justchill.core.ui.atoms.PageHeader
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.TabReselectedEffect
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    modifier: Modifier = Modifier,
    appVersion: String = "",
    commitHash: String = "",
    onCategoriesClick: () -> Unit = {},
    onLoansClick: () -> Unit = {},
    onAboutClick: () -> Unit = {},
    onExportClick: () -> Unit = {},
    onBackupExportClick: () -> Unit = {},
    onCsvExportClick: (TransactionsCsvScope) -> Unit = {},
    onCsvFailureShown: () -> Unit = {},
    onImportClick: () -> Unit = {},
    onImportConfirm: () -> Unit = {},
    onPrivacyClick: () -> Unit = {},
    onSignInClick: () -> Unit = {},
    onSignOutClick: () -> Unit = {},
    onDeleteAccountClick: () -> Unit = {},
    onDeleteAccountConfirm: () -> Unit = {},
    onDialogDismiss: () -> Unit = {},
    onCopyCommitHashClick: () -> Unit = {},
    onBackUpNowClick: () -> Unit = {},
    onVerifyBackupClick: () -> Unit = {},
    onAcknowledgeBackupDestinationClick: () -> Unit = {},
    reselections: Flow<BottomBarRoute> = emptyFlow(),
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val scrollState: ScrollState = rememberScrollState()

    TabReselectedEffect(ProfileRoute, reselections) { scrollState.animateScrollTo(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(scrollState),
    ) {
        PageHeader(title = "Más", modifier = Modifier.padding(top = spacing.s3))
        BackupCallout(
            state = state,
            modifier = Modifier.padding(start = spacing.s4, end = spacing.s4, top = spacing.s3),
        )

        if (state.isCloudBackupAvailable) {
            BackupSection(
                state = state,
                onSignInClick = onSignInClick,
                snapshotActions = SnapshotBackupActions(
                    onBackUpNow = onBackUpNowClick,
                    onVerify = onVerifyBackupClick,
                    onAcknowledgeDestination = onAcknowledgeBackupDestinationClick,
                ),
            )
        }

        if (state.isSignedIn) {
            AccountSection(
                state = state,
                onSignOutClick = onSignOutClick,
                onDeleteAccountClick = onDeleteAccountClick,
                onDeleteAccountConfirm = onDeleteAccountConfirm,
                onDialogDismiss = onDialogDismiss,
            )
        }

        DestinationsSection(
            categoriesLabel = state.categoriesLabel,
            destinations = ProfileDestinationActions(
                onCategoriesClick = onCategoriesClick,
                onLoansClick = onLoansClick,
            ),
        )

        DataSection(
            state = state,
            exportActions = ExportActions(
                onOpen = onExportClick,
                onBackup = onBackupExportClick,
                onCsv = onCsvExportClick,
                onCsvFailureShown = onCsvFailureShown,
            ),
            onImportClick = onImportClick,
            onImportConfirm = onImportConfirm,
            onDialogDismiss = onDialogDismiss,
        )

        AppSection(
            appVersion = appVersion,
            privacyMeta = state.privacyMeta,
            onAboutClick = onAboutClick,
            onPrivacyClick = onPrivacyClick,
        )

        Spacer(Modifier.height(spacing.s6))
        CommitFooter(commitHash = commitHash, onCopyClick = onCopyCommitHashClick)
        Spacer(Modifier.height(spacing.s4))
    }
}

@Preview
@Composable
private fun ProfileScreenLocalOnlyPreview() {
    ProfileScreenStatePreview(ProfileUiState(session = SessionUiState.SignedOut))
}

@Preview
@Composable
private fun ProfileScreenLoadingPreview() {
    ProfileScreenStatePreview(ProfileUiState(isCloudBackupAvailable = true))
}

@Preview
@Composable
private fun ProfileScreenStalePreview() {
    ProfileScreenSignedInPreview(BackupRowUi.Stale(daysSinceLastBackup = 4))
}

@Preview
@Composable
private fun ProfileScreenNeverPreview() {
    ProfileScreenSignedInPreview(BackupRowUi.Never)
}

@Preview
@Composable
private fun ProfileScreenUnreadablePreview() {
    ProfileScreenSignedInPreview(BackupRowUi.Unreadable)
}

@Preview
@Composable
private fun ProfileScreenFailedWithoutRecordPreview() {
    ProfileScreenSignedInPreview(BackupRowUi.Failed(BackupFailureReason.Unauthorized, LastSnapshot.None))
}

@Preview
@Composable
private fun ProfileScreenFailedOfUnknownAgePreview() {
    ProfileScreenSignedInPreview(BackupRowUi.Failed(BackupFailureReason.Network, LastSnapshot.AgeUnknown))
}

@Composable
private fun ProfileScreenSignedInPreview(backupRow: BackupRowUi) {
    ProfileScreenStatePreview(
        ProfileUiState(
            session = SessionUiState.SignedIn("qa@example.com"),
            backupRow = backupRow,
            isCloudBackupAvailable = true,
        ),
    )
}

@Composable
private fun ProfileScreenStatePreview(state: ProfileUiState) {
    EmmTheme {
        ProfileScreen(
            state = state,
            appVersion = "1.0.0",
            commitHash = "4e47828d1f2a3b4c5d6e7f8091a2b3c4d5e6f708",
        )
    }
}
