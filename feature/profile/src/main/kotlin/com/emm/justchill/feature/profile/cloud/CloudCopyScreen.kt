package com.emm.justchill.feature.profile.cloud

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.profile.identity.SessionUiState
import com.emm.justchill.feature.profile.identity.identityLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

@Composable
internal fun CloudCopyScreen(
    state: CloudCopyUiState,
    onBack: () -> Unit,
    onAction: (CloudCopyAction) -> Unit,
    onConsentGive: () -> Unit,
    onConsentPostpone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isAskingConsent) {
        CloudCopyConsentSheet(session = state.session, onGive = onConsentGive, onPostpone = onConsentPostpone)
    }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(title = "Copia en la nube", exit = HeaderExit.Back(onBack))
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            StatusAnswer(state.status)
            if (state.hasDestination) Destination(state.session)
        }
        state.status.action()?.let { action: CloudCopyAction -> PinnedAction(action = action, onAction = onAction) }
    }
}

@Composable
private fun StatusAnswer(status: CloudCopyStatus) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val text: CloudCopyText = status.toText()

    Column(modifier = Modifier.padding(horizontal = spacing.s5)) {
        IconPlate(icon = status.icon(), tint = status.tint(colors), size = spacing.s16)
        Text(
            text = text.title,
            style = LocalEmmType.current.headlineL.copy(lineBreak = LineBreak.Heading),
            color = colors.textPrimary,
            modifier = Modifier.padding(top = spacing.s4).semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
        )
        Text(
            text = text.detail,
            style = LocalEmmType.current.bodyL,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = spacing.s2).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun Destination(session: SessionUiState) {
    SectionTitle(title = "Dónde queda")
    ListRow(
        title = session.identityLabel,
        secondLine = "Para abrirla hay que entrar con esta cuenta",
        isSecondLineWhole = true,
        end = RowEnd.Bare,
        lead = { IconPlate(icon = Icons.Rounded.Mail) },
    )
}

@Composable
private fun PinnedAction(action: CloudCopyAction, onAction: (CloudCopyAction) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    NeutralButton(
        label = action.label,
        onClick = { onAction(action) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.s5, vertical = spacing.s4),
    )
}

private fun CloudCopyStatus.icon(): ImageVector = when (severity()) {
    CloudCopySeverity.Danger -> Icons.Rounded.Error

    CloudCopySeverity.Warning ->
        if (this == CloudCopyStatus.ConsentPending) Icons.Rounded.Info else Icons.Rounded.Warning

    CloudCopySeverity.Normal -> calmIcon()
}

private fun CloudCopyStatus.calmIcon(): ImageVector = when (this) {
    CloudCopyStatus.NeedsAccount -> Icons.Rounded.CloudOff

    is CloudCopyStatus.UpToDate,
    is CloudCopyStatus.BroughtBack,
    -> Icons.Rounded.CloudDone

    else -> Icons.Rounded.CloudUpload
}

private fun CloudCopyStatus.tint(colors: EmmColors): Color = when (severity()) {
    CloudCopySeverity.Danger -> colors.danger
    CloudCopySeverity.Warning -> colors.warning
    CloudCopySeverity.Normal -> calmTint(colors)
}

private fun CloudCopyStatus.calmTint(colors: EmmColors): Color = when (this) {
    CloudCopyStatus.Uploading,
    is CloudCopyStatus.UpToDate,
    is CloudCopyStatus.BroughtBack,
    -> colors.textPrimary

    else -> colors.textSecondary
}

@Preview
@Composable
private fun CloudCopyScreenPreview() {
    CloudCopyScreenOn(isDark = true)
}

@Preview
@Composable
private fun CloudCopyScreenLightPreview() {
    CloudCopyScreenOn(isDark = false)
}

@Composable
private fun CloudCopyScreenOn(isDark: Boolean) {
    val moment = CopyMoment(
        takenAt = LocalDateTime(2026, Month.DECEMBER, 27, 9, 12),
        today = LocalDate(2026, Month.DECEMBER, 27),
    )
    EmmTheme(isDark = isDark) {
        CloudCopyScreen(
            state = CloudCopyUiState(
                session = SessionUiState.SignedIn("ana@example.com"),
                status = CloudCopyStatus.UpToDate(moment, hasSomethingToCopy = true),
            ),
            onBack = {},
            onAction = {},
            onConsentGive = {},
            onConsentPostpone = {},
        )
    }
}
