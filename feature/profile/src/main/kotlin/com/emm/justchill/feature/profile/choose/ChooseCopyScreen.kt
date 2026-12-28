package com.emm.justchill.feature.profile.choose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.profile.cloud.CloudCopyConsentSheet
import com.emm.justchill.feature.profile.cloud.PageAnswer
import com.emm.justchill.feature.profile.identity.SessionUiState
import com.emm.justchill.feature.profile.replace.ReplaceSheet

@Composable
internal fun ChooseCopyScreen(state: ChooseCopyUiState, actions: ChooseCopyActions, modifier: Modifier = Modifier) {
    OpenSheet(state = state, actions = actions)

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(
            title = "Elige una copia".takeUnless { state.isAfterSignIn },
            exit = HeaderExit.Back(actions.onBack),
        )
        Column(modifier = Modifier.weight(1f)) { Copies(state = state, actions = actions) }
        PinnedAction(state = state, actions = actions)
    }
}

@Composable
private fun OpenSheet(state: ChooseCopyUiState, actions: ChooseCopyActions) {
    val dismiss: () -> Unit = { actions.onIntent(ChooseCopyIntent.SheetDismissed) }
    when (val sheet: ChooseCopySheet = state.sheet) {
        ChooseCopySheet.None -> Unit

        is ChooseCopySheet.Replace -> ReplaceSheet(
            question = sheet.question,
            onSaveFirst = { actions.onIntent(ChooseCopyIntent.SavePhoneFirstClicked) },
            onConfirm = { actions.onIntent(ChooseCopyIntent.ReplaceConfirmed) },
            onDismiss = dismiss,
        )

        is ChooseCopySheet.Refused -> RefusedCopySheet(
            refused = sheet.refused,
            onTryAgain = {
                dismiss()
                actions.onIntent(ChooseCopyIntent.CopyChosen(sheet.refused.copy))
            },
            onUpdateApp = {
                dismiss()
                actions.onUpdateApp()
            },
            onDismiss = dismiss,
        )

        ChooseCopySheet.CloudConsent -> CloudCopyConsentSheet(
            session = state.session,
            onGive = { actions.onIntent(ChooseCopyIntent.ConsentGiven) },
            onPostpone = { actions.onIntent(ChooseCopyIntent.ConsentPostponed) },
        )
    }
}

@Composable
private fun Copies(state: ChooseCopyUiState, actions: ChooseCopyActions) {
    val colors: EmmColors = LocalEmmColors.current
    val scrolled: Modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
    when (val copies: AccountCopies = state.copies) {
        AccountCopies.Loading -> LoadingState()

        AccountCopies.NeedsSession -> PageAnswer(
            icon = Icons.Rounded.Lock,
            tint = colors.textSecondary,
            title = "Entra para ver tus copias",
            detail = "Están en tu cuenta.",
            modifier = scrolled,
        )

        AccountCopies.None -> PageAnswer(
            icon = Icons.Rounded.CloudOff,
            tint = colors.textSecondary,
            title = "Esta cuenta no tiene copias",
            detail = noCopiesText(state.session),
            modifier = scrolled,
        )

        is AccountCopies.NotRead -> PageAnswer(
            icon = Icons.Rounded.Error,
            tint = colors.danger,
            title = "No pudimos traer tus copias",
            detail = copies.reason.whyCopiesWereNotRead(),
            modifier = scrolled,
        )

        is AccountCopies.Listed -> CopyList(
            state = state,
            newestFirst = copies.newestFirst,
            onChoose = { copy: CloudSnapshot -> actions.onIntent(ChooseCopyIntent.CopyChosen(copy)) },
            modifier = scrolled,
        )
    }
}

@Composable
private fun PinnedAction(state: ChooseCopyUiState, actions: ChooseCopyActions) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val atTheFoot: Modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.s5, vertical = spacing.s4)
    when (state.copies) {
        AccountCopies.Loading -> Unit

        AccountCopies.NeedsSession ->
            MainButton(label = "Entrar", onClick = actions.onSignIn, modifier = atTheFoot)

        AccountCopies.None ->
            NeutralButton(label = "Cambiar de cuenta", onClick = actions.onChangeIdentity, modifier = atTheFoot)

        is AccountCopies.NotRead -> NeutralButton(
            label = "Reintentar",
            onClick = { actions.onIntent(ChooseCopyIntent.ReadAgainClicked) },
            modifier = atTheFoot,
        )

        is AccountCopies.Listed -> if (state.canKeepThePhone) {
            KeepThePhone(
                isEnabled = state.canChoose,
                onKeep = { actions.onIntent(ChooseCopyIntent.KeepPhoneClicked) },
            )
        }
    }
}

@Preview
@Composable
private fun ChooseCopyScreenPreview() {
    ChooseCopyScreenOn(isDark = true, isAfterSignIn = false)
}

@Preview
@Composable
private fun ChooseCopyScreenLightPreview() {
    ChooseCopyScreenOn(isDark = false, isAfterSignIn = false)
}

@Preview
@Composable
private fun ChooseCopyScreenAfterSignInPreview() {
    ChooseCopyScreenOn(isDark = true, isAfterSignIn = true)
}

@Composable
private fun ChooseCopyScreenOn(isDark: Boolean, isAfterSignIn: Boolean) {
    EmmTheme(isDark = isDark) {
        ChooseCopyScreen(
            state = ChooseCopyUiState(
                isAfterSignIn = isAfterSignIn,
                today = todayInPreview,
                session = SessionUiState.SignedIn("ana@example.com"),
                copies = AccountCopies.Listed(copiesInPreview),
            ),
            actions = ChooseCopyActions(
                onBack = {},
                onSignIn = {},
                onChangeIdentity = {},
                onUpdateApp = {},
                onIntent = {},
            ),
        )
    }
}
