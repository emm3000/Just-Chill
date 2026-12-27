package com.emm.justchill.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.FilledCta
import com.emm.justchill.core.ui.atoms.OutlinedCta
import com.emm.justchill.core.ui.atoms.PageHeader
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
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        PageHeader(title = "Revisa tu correo", icon = Icons.Outlined.MailOutline)
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s6),
            modifier = Modifier.padding(horizontal = spacing.s4, vertical = spacing.s2),
        ) {
            SentLinkText(email = state.email)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.s3)) {
                FilledCta(label = "Abrir mi correo", onClick = { onIntent(AuthIntent.OpenEmailApp) })
                OutlinedCta(label = "Volver a iniciar sesión", onClick = { onIntent(AuthIntent.BackToSignIn) })
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.s1),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "¿No te llegó?",
                    style = LocalEmmType.current.bodyM,
                    color = LocalEmmColors.current.textSecondary,
                )
                AuthTextAction(
                    label = state.resendLabel,
                    onClick = { onIntent(AuthIntent.ResendEmail) },
                    enabled = state.isResendEnabled,
                )
            }
        }
    }
}

@Composable
private fun SentLinkText(email: String) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current

    Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s1)) {
        Text(text = "Te mandamos un enlace a", style = type.bodyL, color = colors.textSecondary)
        Text(text = email, style = type.titleM, color = colors.textPrimary)
        Text(
            text = "Ábrelo para confirmar tu cuenta y vuelve acá.",
            style = type.bodyL,
            color = colors.textSecondary,
        )
    }
}
