package com.emm.justchill.feature.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillManager
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.emm.justchill.core.ui.atoms.ButtonState
import com.emm.justchill.core.ui.atoms.FailureLine
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.MainButtonGround
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.atoms.TypedText
import com.emm.justchill.core.ui.atoms.rememberTypedPassword
import com.emm.justchill.core.ui.atoms.rememberTypedText
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private const val EMAIL_FIELD: String = "email"

@Composable
internal fun AuthFormStep(
    state: AuthUiState.Form,
    onIntent: (AuthIntent) -> Unit,
    onBack: () -> Unit,
    showGoogleSignIn: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val email: TypedText = rememberTypedText(
        recordId = EMAIL_FIELD,
        startingText = state.email,
        onTextChange = { typed: String -> onIntent(AuthIntent.EmailChanged(typed)) },
    )
    val password: TypedText = rememberTypedPassword(
        startingText = state.password,
        onTextChange = { typed: String -> onIntent(AuthIntent.PasswordChanged(typed)) },
    )
    val submitWhatIsShown: () -> Unit = { onIntent(AuthIntent.Submit(email.text, password.text)) }

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.s4)) {
                ScreenHeader(title = null, exit = HeaderExit.Back(onBack))
                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing.s4),
                    modifier = Modifier.padding(horizontal = spacing.s5),
                ) {
                    FormOpening(heading = state.heading, explanation = state.explanation)
                    if (showGoogleSignIn) GoogleSignIn(state = state, onIntent = onIntent)
                    EmailAndPassword(state = state, email = email, password = password, onSubmit = submitWhatIsShown)
                }
            }
            FailureLine(
                message = state.submitFailure,
                failureCount = state.failureCount,
                modifier = Modifier
                    .broughtIntoViewOnFailure(state.submitFailure, state.failureCount)
                    .padding(horizontal = spacing.s5, vertical = spacing.s2),
            )
        }
        MainButton(
            label = state.submitLabel,
            state = state.submitting.toButtonState(busyWhen = Submitting.Email),
            onClick = submitWhatIsShown,
            modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s2),
        )
        ModeToggle(state = state, password = password, onIntent = onIntent)
    }
}

@Composable
private fun FormOpening(heading: String, explanation: String) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current

    Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2)) {
        Text(
            text = heading,
            style = type.headlineL,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(text = explanation, style = type.bodyL, color = colors.textSecondary)
    }
}

@Composable
private fun GoogleSignIn(state: AuthUiState.Form, onIntent: (AuthIntent) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column {
        MainButton(
            label = "Continuar con Google",
            ground = MainButtonGround.TextPrimary,
            state = state.submitting.toButtonState(busyWhen = Submitting.Google),
            leading = {
                Image(
                    painter = painterResource(R.drawable.ic_google),
                    contentDescription = null,
                    modifier = Modifier.size(spacing.s6),
                )
            },
            onClick = { onIntent(AuthIntent.GoogleSignInClicked) },
        )
        FailureLine(
            message = state.googleFailure,
            failureCount = state.failureCount,
            modifier = Modifier
                .broughtIntoViewOnFailure(state.googleFailure, state.failureCount)
                .padding(vertical = spacing.s2),
        )
        Text(
            text = "o con tu correo",
            style = LocalEmmType.current.labelL,
            color = LocalEmmColors.current.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EmailAndPassword(state: AuthUiState.Form, email: TypedText, password: TypedText, onSubmit: () -> Unit) {
    AuthEmailField(
        email = email,
        autofillHint = state.mode.emailAutofillHint,
        error = state.emailError,
        failureCount = state.failureCount,
    )
    AuthPasswordField(
        password = password,
        onSubmit = onSubmit,
        autofillHint = state.mode.passwordAutofillHint,
        error = state.passwordError,
        failureCount = state.failureCount,
    )
}

@Composable
private fun ModeToggle(state: AuthUiState.Form, password: TypedText, onIntent: (AuthIntent) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val autofillManager: AutofillManager? = LocalAutofillManager.current
    val focusManager: FocusManager = LocalFocusManager.current

    QuietButton(
        label = state.toggleLabel,
        isEnabled = state.isIdle,
        onClick = {
            if (password.text.isEmpty()) {
                autofillManager?.cancel()
                focusManager.clearFocus()
            }
            onIntent(AuthIntent.ToggleMode)
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.s5, vertical = spacing.s1),
    )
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

private fun Submitting.toButtonState(busyWhen: Submitting): ButtonState = when (this) {
    Submitting.None -> ButtonState.Enabled
    busyWhen -> ButtonState.Busy
    else -> ButtonState.Disabled
}
