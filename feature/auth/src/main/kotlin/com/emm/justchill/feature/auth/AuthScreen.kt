package com.emm.justchill.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillManager
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.ignoreDoubleTapAcrossPages
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AuthScreen(
    onBack: () -> Unit,
    onOpenEmailApp: () -> Unit,
    showGoogleSignIn: Boolean = true,
    vm: AuthViewModel = koinViewModel(),
) {
    val state: AuthUiState by vm.state.collectAsStateWithLifecycle()
    val currentOnBack: () -> Unit by rememberUpdatedState(onBack)
    val currentOnOpenEmailApp: () -> Unit by rememberUpdatedState(onOpenEmailApp)

    val autofillManager: AutofillManager? = LocalAutofillManager.current
    var signsInWithGoogle: Boolean by rememberSaveable { mutableStateOf(false) }
    val onIntent: (AuthIntent) -> Unit = { intent ->
        if (state.canStartSignIn && intent.startsSignIn) signsInWithGoogle = intent == AuthIntent.GoogleSignInClicked
        vm.onIntent(intent)
    }
    val goBackSavingNoPassword: () -> Unit = {
        if (state is AuthUiState.Form) autofillManager?.cancel()
        vm.onIntent(AuthIntent.Back)
    }

    BackHandler(onBack = goBackSavingNoPassword)

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            AuthEffect.NavigateBack -> {
                if (signsInWithGoogle) autofillManager?.cancel()
                currentOnBack()
            }

            AuthEffect.OpenEmailApp -> currentOnOpenEmailApp()
        }
    }

    AuthContent(
        state = state,
        onIntent = onIntent,
        onBack = goBackSavingNoPassword,
        showGoogleSignIn = showGoogleSignIn,
    )
}

@Composable
internal fun AuthContent(
    state: AuthUiState,
    onIntent: (AuthIntent) -> Unit,
    onBack: () -> Unit = {},
    showGoogleSignIn: Boolean = true,
) {
    val colors: EmmColors = LocalEmmColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .ignoreDoubleTapAcrossPages { state.step },
    ) {
        when (state) {
            is AuthUiState.Form -> AuthFormStep(
                state = state,
                onIntent = onIntent,
                onBack = onBack,
                showGoogleSignIn = showGoogleSignIn,
                modifier = Modifier.weight(1f),
            )

            is AuthUiState.CheckEmail -> CheckEmailStep(
                state = state,
                onIntent = onIntent,
                onBack = onBack,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private enum class AuthStep { SignIn, SignUp, CheckEmail }

private val AuthUiState.step: AuthStep
    get() = when (this) {
        is AuthUiState.Form -> when (mode) {
            AuthMode.SignIn -> AuthStep.SignIn
            AuthMode.SignUp -> AuthStep.SignUp
        }

        is AuthUiState.CheckEmail -> AuthStep.CheckEmail
    }

private val AuthIntent.startsSignIn: Boolean
    get() = this is AuthIntent.Submit || this == AuthIntent.GoogleSignInClicked

private val AuthUiState.canStartSignIn: Boolean
    get() = when (this) {
        is AuthUiState.Form -> isIdle
        is AuthUiState.CheckEmail -> false
    }

@Preview
@Composable
private fun AuthFormSignInPreview() {
    EmmTheme {
        AuthContent(
            state = AuthUiState.Form(
                email = "ana@correo.com",
                password = "password123",
                mode = AuthMode.SignIn,
                submitting = Submitting.None,
            ),
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun AuthFormSignUpPreview() {
    EmmTheme {
        AuthContent(
            state = AuthUiState.Form(
                email = "",
                password = "",
                mode = AuthMode.SignUp,
                submitting = Submitting.None,
            ),
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun AuthFormSignInLoadingPreview() {
    EmmTheme {
        AuthContent(
            state = AuthUiState.Form(
                email = "ana@correo.com",
                password = "password123",
                mode = AuthMode.SignIn,
                submitting = Submitting.Email,
            ),
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun AuthCheckEmailPreview() {
    EmmTheme {
        AuthContent(
            state = AuthUiState.CheckEmail(
                email = "ana@correo.com",
                isResending = false,
            ),
            onIntent = {},
        )
    }
}
