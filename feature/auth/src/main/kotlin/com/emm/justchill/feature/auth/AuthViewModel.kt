package com.emm.justchill.feature.auth

import com.emm.justchill.core.domain.auth.ResendConfirmationEmailUseCase
import com.emm.justchill.core.domain.auth.SignInUseCase
import com.emm.justchill.core.domain.auth.SignInWithGoogleUseCase
import com.emm.justchill.core.domain.auth.SignUpResult
import com.emm.justchill.core.domain.auth.SignUpUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

class AuthViewModel(
    private val signIn: SignInUseCase,
    private val signUp: SignUpUseCase,
    private val signInWithGoogle: SignInWithGoogleUseCase,
    private val resendConfirmationEmail: ResendConfirmationEmailUseCase,
    private val googleServerClientId: String,
    private val googleSignInLauncher: GoogleSignInLauncher,
) : MviViewModel<AuthUiState, AuthIntent, AuthEffect>(AuthUiState.Form()) {

    private var submitJob: Job? = null
    private var resendJob: Job? = null

    override fun onIntent(intent: AuthIntent) = when (intent) {
        is AuthIntent.EmailChanged -> updateForm { withEmail(intent.value) }
        is AuthIntent.PasswordChanged -> updateForm { withPassword(intent.value) }
        AuthIntent.ToggleMode -> updateForm { copy(mode = mode.toggled(), failure = null) }
        AuthIntent.BackToSignIn -> backToSignIn()
        is AuthIntent.Submit -> submit(intent)
        AuthIntent.GoogleSignInClicked -> submitWithGoogle()
        AuthIntent.ResendEmail -> resendEmail()
        AuthIntent.OpenEmailApp -> openEmailApp()
        AuthIntent.Back -> back()
    }

    private fun submit(shown: AuthIntent.Submit) {
        updateForm { withEmail(shown.email).withPassword(shown.password) }
        launchSubmitting(by = Submitting.Email) { form ->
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
    }

    private fun submitWithGoogle() = launchSubmitting(by = Submitting.Google) {
        if (googleServerClientId.isBlank()) {
            updateForm { failedWith(googleFailure(AuthMessage.GoogleSignInFailed)) }
            return@launchSubmitting
        }
        when (val result: GoogleSignInResult = googleSignInLauncher.signIn(googleServerClientId)) {
            is GoogleSignInResult.Success -> {
                signInWithGoogle(result.idToken, result.rawNonce)
                sendEffect(AuthEffect.NavigateBack)
            }

            GoogleSignInResult.Cancelled -> Unit

            GoogleSignInResult.NoCredentials ->
                updateForm { failedWith(googleFailure(AuthMessage.GoogleAccountUnavailable)) }

            is GoogleSignInResult.Failure ->
                updateForm { failedWith(googleFailure(AuthMessage.GoogleSignInFailed)) }
        }
    }

    private fun resendEmail() {
        val check: AuthUiState.CheckEmail = currentState as? AuthUiState.CheckEmail ?: return
        if (check.isResending || !check.canResend) return
        updateCheckEmail { copy(isResending = true, resendFailure = null) }
        resendJob = launchSafe(
            onError = { error ->
                updateCheckEmail { refusedBy(error) }
                null
            },
        ) {
            resendConfirmationEmail(check.email)
            coolDownResend()
        }
    }

    private suspend fun coolDownResend() {
        updateCheckEmail { copy(isResending = false, canResend = false) }
        delay(RESEND_COOLDOWN_MS)
        updateCheckEmail { copy(canResend = true) }
    }

    private fun openEmailApp() {
        if (currentState is AuthUiState.CheckEmail) sendEffect(AuthEffect.OpenEmailApp)
    }

    private fun back() = when (currentState) {
        is AuthUiState.CheckEmail -> backToSignIn()

        is AuthUiState.Form -> {
            submitJob?.cancel()
            sendEffect(AuthEffect.NavigateBack)
        }
    }

    private fun backToSignIn() {
        resendJob?.cancel()
        updateCheckEmail { AuthUiState.Form(email = email) }
    }

    private fun launchSubmitting(by: Submitting, block: suspend (AuthUiState.Form) -> Unit) {
        val form: AuthUiState.Form = currentState as? AuthUiState.Form ?: return
        if (form.submitting != Submitting.None) return
        updateForm { copy(submitting = by, failure = null) }
        submitJob = launchSafe(
            onError = { error ->
                updateForm { refusedBy(error, by, submitted = form) }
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

    private inline fun updateForm(crossinline reducer: AuthUiState.Form.() -> AuthUiState) = updateState {
        when (this) {
            is AuthUiState.Form -> reducer()
            is AuthUiState.CheckEmail -> this
        }
    }

    private inline fun updateCheckEmail(crossinline reducer: AuthUiState.CheckEmail.() -> AuthUiState) = updateState {
        when (this) {
            is AuthUiState.CheckEmail -> reducer()
            is AuthUiState.Form -> this
        }
    }

    private companion object {
        const val RESEND_COOLDOWN_MS: Long = 30_000L
    }
}

private val EMAIL_FAILURES: Set<AuthFailurePlace> = setOf(AuthFailurePlace.Email, AuthFailurePlace.EmailAndPassword)

private val PASSWORD_FAILURES: Set<AuthFailurePlace> =
    setOf(AuthFailurePlace.Password, AuthFailurePlace.EmailAndPassword)

private fun AuthMode.toggled(): AuthMode = if (this == AuthMode.SignIn) AuthMode.SignUp else AuthMode.SignIn

private fun AuthUiState.Form.withEmail(shown: String): AuthUiState.Form =
    if (shown == email) this else copy(email = shown).without(EMAIL_FAILURES)

private fun AuthUiState.Form.withPassword(shown: String): AuthUiState.Form =
    if (shown == password) this else copy(password = shown).without(PASSWORD_FAILURES)

private fun AuthUiState.Form.without(places: Set<AuthFailurePlace>): AuthUiState.Form =
    if (failure?.place in places) copy(failure = null) else this

private fun AuthUiState.Form.failedWith(failure: AuthFailure): AuthUiState.Form =
    copy(failure = failure, failureCount = failureCount + 1)

private fun AuthUiState.Form.refusedBy(
    error: DomainException,
    by: Submitting,
    submitted: AuthUiState.Form,
): AuthUiState {
    if (by == Submitting.Email && error.validationCode == ValidationCode.EmailNotConfirmed) {
        return AuthUiState.CheckEmail(submitted.email.trim(), CheckEmailReason.SignInUnconfirmed)
    }
    return failedWith(error.toAuthFailure(by, submitted.mode))
}

private fun AuthUiState.CheckEmail.refusedBy(error: DomainException): AuthUiState.CheckEmail =
    copy(isResending = false, resendFailure = error.toResendFailure(), failureCount = failureCount + 1)

private fun googleFailure(message: AuthMessage): AuthFailure = AuthFailure(AuthFailurePlace.GoogleButton, message.text)
