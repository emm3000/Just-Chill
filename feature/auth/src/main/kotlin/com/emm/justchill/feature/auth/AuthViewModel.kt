package com.emm.justchill.feature.auth

import com.emm.justchill.core.domain.auth.ResendConfirmationEmailUseCase
import com.emm.justchill.core.domain.auth.SignInUseCase
import com.emm.justchill.core.domain.auth.SignInWithGoogleUseCase
import com.emm.justchill.core.domain.auth.SignUpResult
import com.emm.justchill.core.domain.auth.SignUpUseCase
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.delay

class AuthViewModel(
    private val signIn: SignInUseCase,
    private val signUp: SignUpUseCase,
    private val signInWithGoogle: SignInWithGoogleUseCase,
    private val resendConfirmationEmail: ResendConfirmationEmailUseCase,
    private val googleServerClientId: String,
    private val googleSignInLauncher: GoogleSignInLauncher,
) : MviViewModel<AuthUiState, AuthIntent, AuthEffect>(AuthUiState.Form()) {

    override fun onIntent(intent: AuthIntent) = when (intent) {
        is AuthIntent.EmailChanged -> updateForm { copy(email = intent.value).without(EMAIL_FAILURES) }
        is AuthIntent.PasswordChanged -> updateForm { copy(password = intent.value).without(PASSWORD_FAILURES) }
        AuthIntent.ToggleMode -> updateForm { copy(mode = mode.toggled(), failure = null) }
        AuthIntent.BackToSignIn -> updateCheckEmail { AuthUiState.Form(email = email) }
        AuthIntent.Submit -> submit()
        AuthIntent.GoogleSignInClicked -> submitWithGoogle()
        AuthIntent.ResendEmail -> resendEmail()
        AuthIntent.OpenEmailApp -> openEmailApp()
        AuthIntent.Back -> back()
    }

    private fun submit() = launchSubmitting(by = Submitting.Email) { form ->
        val email: String = form.email.trim()
        when (form.mode) {
            AuthMode.SignIn -> {
                signIn(email, form.password)
                sendEffect(AuthEffect.NavigateBack)
            }

            AuthMode.SignUp -> when (signUp(email, form.password)) {
                is SignUpResult.SignedIn -> sendEffect(AuthEffect.NavigateBack)

                SignUpResult.ConfirmationPending ->
                    updateState { AuthUiState.CheckEmail(email = email) }
            }
        }
    }

    private fun submitWithGoogle() = launchSubmitting(by = Submitting.Google) {
        if (googleServerClientId.isBlank()) {
            showFailure(googleFailure(AuthMessage.GoogleSignInFailed))
            return@launchSubmitting
        }
        when (val result: GoogleSignInResult = googleSignInLauncher.signIn(googleServerClientId)) {
            is GoogleSignInResult.Success -> {
                signInWithGoogle(result.idToken, result.rawNonce)
                sendEffect(AuthEffect.NavigateBack)
            }

            GoogleSignInResult.Cancelled -> Unit

            GoogleSignInResult.NoCredentials ->
                showFailure(googleFailure(AuthMessage.GoogleAccountUnavailable))

            is GoogleSignInResult.Failure ->
                showFailure(googleFailure(AuthMessage.GoogleSignInFailed))
        }
    }

    private fun resendEmail() {
        val check: AuthUiState.CheckEmail = currentState as? AuthUiState.CheckEmail ?: return
        if (check.isResending || !check.canResend) return
        updateCheckEmail { copy(isResending = true, resendFailure = null) }
        launchSafe(
            onError = { error ->
                updateCheckEmail { copy(resendFailure = error.toResendFailure(), failureCount = failureCount + 1) }
                null
            },
        ) {
            try {
                resendConfirmationEmail(check.email)
            } finally {
                updateCheckEmail { copy(isResending = false) }
            }
            coolDownResend()
        }
    }

    private suspend fun coolDownResend() {
        updateCheckEmail { copy(canResend = false) }
        delay(RESEND_COOLDOWN_MS)
        updateCheckEmail { copy(canResend = true) }
    }

    private fun openEmailApp() {
        if (currentState is AuthUiState.CheckEmail) sendEffect(AuthEffect.OpenEmailApp)
    }

    private fun back() = when (currentState) {
        is AuthUiState.CheckEmail -> updateCheckEmail { AuthUiState.Form(email = email) }
        is AuthUiState.Form -> sendEffect(AuthEffect.NavigateBack)
    }

    private fun launchSubmitting(by: Submitting, block: suspend (AuthUiState.Form) -> Unit) {
        val form: AuthUiState.Form = currentState as? AuthUiState.Form ?: return
        if (form.submitting != Submitting.None) return
        updateForm { copy(submitting = by, failure = null) }
        launchSafe(
            onError = { error ->
                showFailure(error.toAuthFailure(by, form.mode))
                null
            },
        ) {
            try {
                block(form)
            } finally {
                updateForm { copy(submitting = Submitting.None) }
            }
        }
    }

    private fun showFailure(failure: AuthFailure) =
        updateForm { copy(failure = failure, failureCount = failureCount + 1) }

    private inline fun updateForm(crossinline reducer: AuthUiState.Form.() -> AuthUiState) =
        updateState { if (this is AuthUiState.Form) reducer() else this }

    private inline fun updateCheckEmail(crossinline reducer: AuthUiState.CheckEmail.() -> AuthUiState) =
        updateState { if (this is AuthUiState.CheckEmail) reducer() else this }

    private companion object {
        const val RESEND_COOLDOWN_MS: Long = 30_000L
        val EMAIL_FAILURES: Set<AuthFailurePlace> = setOf(AuthFailurePlace.Email, AuthFailurePlace.EmailAndPassword)
        val PASSWORD_FAILURES: Set<AuthFailurePlace> =
            setOf(AuthFailurePlace.Password, AuthFailurePlace.EmailAndPassword)
    }
}

private fun AuthMode.toggled(): AuthMode = if (this == AuthMode.SignIn) AuthMode.SignUp else AuthMode.SignIn

private fun AuthUiState.Form.without(places: Set<AuthFailurePlace>): AuthUiState.Form =
    if (failure?.place in places) copy(failure = null) else this

private fun googleFailure(message: AuthMessage): AuthFailure = AuthFailure(AuthFailurePlace.GoogleButton, message.text)
