package com.emm.justchill.feature.profile.cloud

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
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
        state.status.action()?.let { action: CloudCopyAction ->
            PinnedAction(action = action, isBusy = state.isLookingForCopies, onAction = onAction)
        }
    }
}

@Composable
private fun StatusAnswer(status: CloudCopyStatus) {
    val text: CloudCopyText = status.toText()
    PageAnswer(
        icon = status.icon(),
        tint = status.tint(LocalEmmColors.current),
        title = text.title,
        detail = text.detail,
    )
}

@Composable
private fun Destination(session: SessionUiState) {
    SectionTitle(title = "Dónde queda")
    ListRow(
        title = session.identityLabel,
        secondLine = "Para abrirla hay que entrar con esta cuenta",
        end = RowEnd.Bare,
        lead = { IconPlate(icon = Icons.Rounded.Mail) },
    )
}

@Composable
private fun PinnedAction(action: CloudCopyAction, isBusy: Boolean, onAction: (CloudCopyAction) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    NeutralButton(
        label = action.label,
        onClick = { onAction(action) },
        state = if (isBusy) ButtonState.Busy else ButtonState.Enabled,
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.s5, vertical = spacing.s4),
    )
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
