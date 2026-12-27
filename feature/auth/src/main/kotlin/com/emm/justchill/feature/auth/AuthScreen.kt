package com.emm.justchill.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.ui.atoms.BackBtn
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.atoms.showEmmSnackbar
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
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
    val snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
    val state: AuthUiState by vm.state.collectAsStateWithLifecycle()
    val currentOnBack: () -> Unit by rememberUpdatedState(onBack)
    val currentOnOpenEmailApp: () -> Unit by rememberUpdatedState(onOpenEmailApp)

    BackHandler(enabled = state is AuthUiState.CheckEmail) { vm.onIntent(AuthIntent.Back) }

    EffectsWhenResumed(vm.effect) { effect ->
        when (effect) {
            AuthEffect.NavigateBack -> currentOnBack()

            AuthEffect.OpenEmailApp -> currentOnOpenEmailApp()

            is AuthEffect.ShowError -> snackbarHostState.showEmmSnackbar(
                message = effect.error.toUserMessage(),
                tone = EmmSnackbarTone.Error,
            )

            is AuthEffect.Notify -> snackbarHostState.showEmmSnackbar(
                message = effect.message.text,
                tone = when (effect.message) {
                    AuthMessage.GoogleAccountUnavailable,
                    AuthMessage.GoogleSignInFailed,
                    -> EmmSnackbarTone.Error

                    AuthMessage.ConfirmationLinkResent -> EmmSnackbarTone.Success
                },
            )
        }
    }

    AuthContent(
        state = state,
        onIntent = vm::onIntent,
        snackbarHostState = snackbarHostState,
        showGoogleSignIn = showGoogleSignIn,
    )
}

@Composable
private fun AuthContent(
    state: AuthUiState,
    onIntent: (AuthIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    showGoogleSignIn: Boolean = true,
) {
    val colors: EmmColors = LocalEmmColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        JcTopBar(
            title = state.title,
            left = { BackBtn(onClick = { onIntent(AuthIntent.Back) }) },
        )

        when (state) {
            is AuthUiState.Form -> AuthFormStep(
                state = state,
                onIntent = onIntent,
                showGoogleSignIn = showGoogleSignIn,
                snackbarHostState = snackbarHostState,
                modifier = Modifier.weight(1f),
            )

            is AuthUiState.CheckEmail -> {
                CheckEmailStep(
                    state = state,
                    onIntent = onIntent,
                    modifier = Modifier.weight(1f),
                )
                AuthSnackbarHost(hostState = snackbarHostState)
            }
        }
    }
}

@Preview
@Composable
private fun AuthFormSignInPreview() {
    EmmTheme {
        AuthContent(
            state = AuthUiState.Form(
                email = "hola@ejemplo.com",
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
                email = "hola@ejemplo.com",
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
                email = "hola@ejemplo.com",
                isResending = false,
            ),
            onIntent = {},
        )
    }
}
