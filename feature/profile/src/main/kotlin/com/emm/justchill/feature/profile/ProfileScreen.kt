package com.emm.justchill.feature.profile

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.profile.cloud.CloudCopyAction
import com.emm.justchill.feature.profile.cloud.CloudCopyConsentSheet
import com.emm.justchill.feature.profile.cloud.CloudCopyNotice
import com.emm.justchill.feature.profile.cloud.CloudCopyStatus
import com.emm.justchill.feature.profile.cloud.CopyMoment
import com.emm.justchill.feature.profile.cloud.EarlierCopy
import com.emm.justchill.feature.profile.identity.SessionUiState
import com.emm.justchill.feature.profile.replace.ReplaceSheet
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    modifier: Modifier = Modifier,
    appVersion: String = "",
    onLimitClick: () -> Unit = {},
    onCategoriesClick: () -> Unit = {},
    onAccountsClick: () -> Unit = {},
    onExportClick: () -> Unit = {},
    onCopyExportClick: () -> Unit = {},
    onCsvExportClick: () -> Unit = {},
    onCsvFailureShow: () -> Unit = {},
    onBringCopyClick: () -> Unit = {},
    onChooseAnotherFile: () -> Unit = {},
    onSaveFirstClick: () -> Unit = {},
    onReplaceConfirm: () -> Unit = {},
    onUpdateAppClick: () -> Unit = {},
    onPrivacyClick: () -> Unit = {},
    onSignInClick: () -> Unit = {},
    onIdentityClick: () -> Unit = {},
    onDialogDismiss: () -> Unit = {},
    onCloudCopyClick: () -> Unit = {},
    onCloudCopyAction: (CloudCopyAction) -> Unit = {},
    onConsentGive: () -> Unit = {},
    onThemeClick: () -> Unit = {},
    onThemeChoose: (ThemeChoice) -> Unit = {},
    onBack: () -> Unit = {},
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val scrollState: ScrollState = rememberScrollState()

    when (val dialog: ProfileDialog = state.dialog) {
        ProfileDialog.None -> Unit

        ProfileDialog.Export -> ExportSheet(
            op = state.op,
            csvFailure = state.csvFailure,
            actions = ExportActions(
                onCopy = onCopyExportClick,
                onCsv = onCsvExportClick,
                onCsvFailureShow = onCsvFailureShow,
            ),
            onDismiss = onDialogDismiss,
        )

        is ProfileDialog.Replace -> ReplaceSheet(
            question = dialog.question,
            onSaveFirst = onSaveFirstClick,
            onConfirm = onReplaceConfirm,
            onDismiss = onDialogDismiss,
        )

        is ProfileDialog.FileRefused -> FileRefusedSheet(
            reason = dialog.reason,
            onChooseAnother = onChooseAnotherFile,
            onUpdateApp = onUpdateAppClick,
            onDismiss = onDialogDismiss,
        )

        ProfileDialog.CloudConsent -> CloudCopyConsentSheet(
            session = state.session,
            onGive = onConsentGive,
            onPostpone = onDialogDismiss,
        )

        ProfileDialog.Theme -> ThemeSheet(chosen = state.theme, onChoose = onThemeChoose, onDismiss = onDialogDismiss)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LocalEmmColors.current.bg)
            .verticalScroll(scrollState),
    ) {
        ScreenHeader(title = "Ajustes", exit = HeaderExit.Back(onBack))
        if (state.isCloudBackupAvailable) {
            CloudCopyNotice(
                status = state.cloudCopy,
                onAction = onCloudCopyAction,
                isLookingForCopies = state.isLookingForCopies,
                modifier = Modifier.padding(start = spacing.s5, top = spacing.s3, end = spacing.s5),
            )
        }
        MonthSection(
            state = state,
            onLimitClick = onLimitClick,
            onCategoriesClick = onCategoriesClick,
            onAccountsClick = onAccountsClick,
        )
        DataSection(
            state = state,
            onCloudCopyClick = onCloudCopyClick,
            onSignInClick = onSignInClick,
            onExportClick = onExportClick,
            onBringCopyClick = onBringCopyClick,
        )
        AppSection(theme = state.theme, onThemeClick = onThemeClick, onPrivacyClick = onPrivacyClick)
        if (state.hasIdentitySection) IdentitySection(state = state, onIdentityClick = onIdentityClick)
        AppVersion(appVersion)
    }
}

@Composable
private fun AppVersion(appVersion: String) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    Text(
        text = "Versión $appVersion",
        style = LocalEmmType.current.bodyM,
        color = LocalEmmColors.current.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.s5, vertical = spacing.s6),
    )
}

@Preview
@Composable
private fun ProfileScreenLocalOnlyPreview() {
    ProfileScreenPreview(ProfileUiState(session = SessionUiState.SignedOut))
}

@Preview
@Composable
private fun ProfileScreenLocalOnlyLightPreview() {
    ProfileScreenPreview(ProfileUiState(session = SessionUiState.SignedOut), isDark = false)
}

@Preview
@Composable
private fun ProfileScreenSignedInWithoutTheCloudPreview() {
    ProfileScreenPreview(ProfileUiState(session = SessionUiState.SignedIn("qa@example.com")))
}

@Preview
@Composable
private fun ProfileScreenSignedOutPreview() {
    ProfileScreenPreview(ProfileUiState(session = SessionUiState.SignedOut, isCloudBackupAvailable = true))
}

@Preview
@Composable
private fun ProfileScreenStalePreview() {
    val moment = CopyMoment(
        takenAt = LocalDateTime(2026, Month.DECEMBER, 15, 9, 12),
        today = LocalDate(2026, Month.DECEMBER, 27),
    )
    ProfileScreenSignedInPreview(CloudCopyStatus.Stale(moment))
}

@Preview
@Composable
private fun ProfileScreenFailedPreview() {
    ProfileScreenSignedInPreview(CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.NoRecord))
}

@Composable
private fun ProfileScreenSignedInPreview(cloudCopy: CloudCopyStatus) {
    ProfileScreenPreview(
        ProfileUiState(
            session = SessionUiState.SignedIn("qa@example.com"),
            cloudCopy = cloudCopy,
            isCloudBackupAvailable = true,
        ),
    )
}

private val previewLimit: Money = Money(180_000L)

@Composable
private fun ProfileScreenPreview(state: ProfileUiState, isDark: Boolean = true) {
    EmmTheme(isDark = isDark) {
        ProfileScreen(
            state = state.copy(
                monthlyLimit = MonthlyLimitUi.Answered(previewLimit),
                categoryCount = 15,
                accountNames = listOf("Yape", "Efectivo", "BCP"),
            ),
            appVersion = "2.7.0",
        )
    }
}
