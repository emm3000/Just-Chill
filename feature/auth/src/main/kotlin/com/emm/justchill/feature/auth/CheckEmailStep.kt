package com.emm.justchill.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.atoms.FailureLine
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.InlineAction
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.navigation.rememberTapsWhenResumed
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun CheckEmailStep(
    state: AuthUiState.CheckEmail,
    onIntent: (AuthIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val onOpenEmailAppTap: (AuthIntent.OpenEmailApp) -> Unit = rememberTapsWhenResumed(onIntent)

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s4),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            ScreenHeader(title = null, exit = HeaderExit.Back(onBack))
            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.s2),
                modifier = Modifier.padding(horizontal = spacing.s5),
            ) {
                Text(
                    text = "Revisa tu correo",
                    style = type.headlineL,
                    color = colors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Text(text = state.explanation, style = type.bodyL, color = colors.textSecondary)
            }
            ResendLink(state = state, onIntent = onIntent, modifier = Modifier.padding(horizontal = spacing.s5))
        }
        MainButton(
            label = "Abrir mi correo",
            onClick = { onOpenEmailAppTap(AuthIntent.OpenEmailApp) },
            modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s2),
        )
        QuietButton(
            label = "Entrar",
            onClick = { onIntent(AuthIntent.BackToSignIn) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.s5, vertical = spacing.s1),
        )
    }
}

@Composable
private fun ResendLink(state: AuthUiState.CheckEmail, onIntent: (AuthIntent) -> Unit, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier) {
        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.heightIn(min = spacing.s12)) {
            if (state.resentNotice == null) {
                InlineAction(
                    action = LabeledAction(
                        label = "Enviar otra vez",
                        onClick = { onIntent(AuthIntent.ResendEmail) },
                    ),
                    isBusy = state.isResending,
                )
            }
            ResentNotice(notice = state.resentNotice)
        }
        FailureLine(
            message = state.resendFailure,
            failureCount = state.failureCount,
            modifier = Modifier.broughtIntoViewOnFailure(state.resendFailure, state.failureCount),
        )
    }
}

@Composable
private fun ResentNotice(notice: String?) {
    Box(
        modifier = Modifier.semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
            if (notice != null) contentDescription = notice
        },
    ) {
        if (notice != null) {
            Text(
                text = notice,
                style = LocalEmmType.current.titleM,
                color = LocalEmmColors.current.textSecondary,
                modifier = Modifier.semantics { hideFromAccessibility() },
            )
        }
    }
}
