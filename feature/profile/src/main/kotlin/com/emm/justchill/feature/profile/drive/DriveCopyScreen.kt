package com.emm.justchill.feature.profile.drive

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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.FailureLine
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.atoms.QuietButtonTone
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private const val COPY_NOW: String = "Guardar ahora"

@Composable
internal fun DriveCopyScreen(
    state: DriveCopyUiState,
    onBack: () -> Unit,
    onIntent: (DriveCopyIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    state.deletion?.let { deletion: DriveCopyDeletion -> DeleteCopiesSheet(deletion = deletion, onIntent = onIntent) }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(title = "Copia en Google Drive", exit = HeaderExit.Back(onBack))
        when (val page: DriveCopyPage = state.page) {
            DriveCopyPage.Reading -> LoadingState()

            DriveCopyPage.Unreadable -> FailedState(
                title = "No pudimos revisar si te falta guardar algo",
                onRetry = { onIntent(DriveCopyIntent.RetryClicked) },
            )

            DriveCopyPage.Off -> CopiesOff(isConnecting = state.isConnecting, onIntent = onIntent)

            is DriveCopyPage.On -> CopiesOn(page = page, state = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun CopiesOff(isConnecting: Boolean, onIntent: (DriveCopyIntent) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = spacing.s5)) {
        Explanation(text = WHAT_IS_KEPT_AND_WHERE)
        ConnectButton(isConnecting = isConnecting, onIntent = onIntent)
    }
}

@Composable
private fun CopiesOn(page: DriveCopyPage.On, state: DriveCopyUiState, onIntent: (DriveCopyIntent) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = spacing.s5)) {
        Text(
            text = page.title(),
            style = LocalEmmType.current.headlineL.copy(lineBreak = LineBreak.Heading),
            color = LocalEmmColors.current.textPrimary,
            modifier = Modifier.padding(top = spacing.s2).semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
        )
        Explanation(text = page.lastCopyLine())
        when (page) {
            is DriveCopyPage.NothingToKeep -> Unit
            is DriveCopyPage.Copying -> MainButton(label = COPY_NOW, onClick = {}, state = ButtonState.Busy)
            is DriveCopyPage.Waiting -> NextCopy(page = page, isConnecting = state.isConnecting, onIntent = onIntent)
        }
        QuietButton(
            label = "Dejar de guardar",
            onClick = { onIntent(DriveCopyIntent.TurnOffClicked) },
            modifier = Modifier.fillMaxWidth().padding(top = spacing.s6),
        )
        QuietButton(
            label = if (state.isCountingCopies) "Contando tus copias…" else "Borrar mis copias",
            onClick = { onIntent(DriveCopyIntent.DeleteClicked) },
            tone = QuietButtonTone.Danger,
            isEnabled = !state.isCountingCopies,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun NextCopy(page: DriveCopyPage.Waiting, isConnecting: Boolean, onIntent: (DriveCopyIntent) -> Unit) {
    if (!page.isUpToDate && page.failure == null) Explanation(text = WHEN_CHANGES_ARE_KEPT)
    val failure: String? = page.failureLine()
    FailureLine(
        message = failure,
        failureCount = 0,
        modifier = Modifier.padding(
            bottom = if (failure == null) LocalEmmSpacing.current.s0 else LocalEmmSpacing.current.s4,
        ),
    )
    if (page.failure == DriveCopyFailure.AccessLost) {
        ConnectButton(isConnecting = isConnecting, onIntent = onIntent)
    } else {
        MainButton(label = COPY_NOW, onClick = { onIntent(DriveCopyIntent.CopyNowClicked) })
    }
}

@Composable
private fun ConnectButton(isConnecting: Boolean, onIntent: (DriveCopyIntent) -> Unit) {
    MainButton(
        label = "Conectar Google",
        onClick = { onIntent(DriveCopyIntent.ConnectClicked) },
        state = if (isConnecting) ButtonState.Busy else ButtonState.Enabled,
    )
}

@Composable
private fun Explanation(text: String) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    Text(
        text = text,
        style = LocalEmmType.current.bodyL,
        color = LocalEmmColors.current.textSecondary,
        modifier = Modifier.padding(top = spacing.s1, bottom = spacing.s4),
    )
}

@PreviewAtom
@Composable
private fun DriveCopyScreenPreview() {
    EmmTheme {
        DriveCopyScreen(
            state = DriveCopyUiState(DriveCopyPage.Waiting("30 dic, 21:40", isUpToDate = true, failure = null)),
            onBack = {},
            onIntent = {},
        )
    }
}

@PreviewAtom
@Composable
private fun DriveCopyScreenOffPreview() {
    EmmTheme(isDark = false) {
        DriveCopyScreen(state = DriveCopyUiState(DriveCopyPage.Off), onBack = {}, onIntent = {})
    }
}
