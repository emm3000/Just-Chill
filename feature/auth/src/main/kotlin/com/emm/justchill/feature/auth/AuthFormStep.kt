package com.emm.justchill.feature.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillManager
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.emm.justchill.core.ui.atoms.CtaInteraction
import com.emm.justchill.core.ui.atoms.Hairline
import com.emm.justchill.core.ui.atoms.OutlinedCta
import com.emm.justchill.core.ui.atoms.PageHeader
import com.emm.justchill.core.ui.atoms.StickyCTA
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun AuthFormStep(
    state: AuthUiState.Form,
    onIntent: (AuthIntent) -> Unit,
    showGoogleSignIn: Boolean,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val autofillManager: AutofillManager? = LocalAutofillManager.current
    val focusManager: FocusManager = LocalFocusManager.current

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            PageHeader(title = state.heading)
            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.s6),
                modifier = Modifier.padding(horizontal = spacing.s4, vertical = spacing.s2),
            ) {
                Text(
                    text = "Tu data vive en tu celular. Con una cuenta, que es opcional, guardas una copia de " +
                        "respaldo y tú decides cuándo restaurarla.",
                    style = LocalEmmType.current.bodyM,
                    color = LocalEmmColors.current.textSecondary,
                )
                if (showGoogleSignIn) {
                    GoogleSignIn(
                        interaction = state.submitting.toCtaInteraction(busyWhen = Submitting.Google),
                        onClick = { onIntent(AuthIntent.GoogleSignInClicked) },
                    )
                }
                AuthField(
                    label = "Correo",
                    value = state.email,
                    onValueChange = { onIntent(AuthIntent.EmailChanged(it)) },
                    placeholder = "hola@ejemplo.com",
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    autofillHint = state.mode.emailAutofillHint,
                    error = state.emailError,
                )
                Column(verticalArrangement = Arrangement.spacedBy(spacing.s2)) {
                    AuthPasswordField(
                        password = state.password,
                        onPasswordChange = { onIntent(AuthIntent.PasswordChanged(it)) },
                        onSubmit = { onIntent(AuthIntent.Submit) },
                        autofillHint = state.mode.passwordAutofillHint,
                        error = state.passwordError,
                    )
                    AuthTextAction(
                        label = state.toggleLabel,
                        onClick = {
                            if (state.password.isEmpty()) {
                                autofillManager?.cancel()
                                focusManager.clearFocus()
                            }
                            onIntent(AuthIntent.ToggleMode)
                        },
                    )
                }
            }
        }

        AuthSnackbarHost(hostState = snackbarHostState)
        StickyCTA(
            label = state.submitLabel,
            interaction = state.submitting.toCtaInteraction(busyWhen = Submitting.Email),
            onClick = { onIntent(AuthIntent.Submit) },
        )
    }
}

@Composable
private fun GoogleSignIn(interaction: CtaInteraction, onClick: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.s4)) {
        OutlinedCta(
            label = "Continuar con Google",
            interaction = interaction,
            leading = {
                Image(
                    painter = painterResource(R.drawable.ic_google),
                    contentDescription = null,
                    modifier = Modifier.size(spacing.s5),
                )
            },
            onClick = onClick,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        ) {
            Hairline(modifier = Modifier.weight(1f))
            Text(text = "o", style = LocalEmmType.current.bodyM, color = LocalEmmColors.current.textSecondary)
            Hairline(modifier = Modifier.weight(1f))
        }
    }
}

private val AuthMode.emailAutofillHint: ContentType
    get() = when (this) {
        AuthMode.SignIn -> ContentType.Username
        AuthMode.SignUp -> ContentType.NewUsername
    }

private val AuthMode.passwordAutofillHint: ContentType
    get() = when (this) {
        AuthMode.SignIn -> ContentType.Password
        AuthMode.SignUp -> ContentType.NewPassword
    }

private fun Submitting.toCtaInteraction(busyWhen: Submitting): CtaInteraction = when (this) {
    Submitting.None -> CtaInteraction.Enabled
    busyWhen -> CtaInteraction.Loading
    else -> CtaInteraction.Disabled
}
