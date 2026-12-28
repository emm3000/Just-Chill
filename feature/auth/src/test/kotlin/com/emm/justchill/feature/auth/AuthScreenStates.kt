package com.emm.justchill.feature.auth

import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.presentation.error.toUserMessage

internal val authScreenStates: Map<String, AuthUiState> = mapOf(
    "Entrar" to AuthUiState.Form(),
    "Entrar filled" to AuthUiState.Form(email = "ana@correo.com", password = "clave-segura-1"),
    "Entrar in flight" to AuthUiState.Form(submitting = Submitting.Email),
    "Entrar with Google in flight" to AuthUiState.Form(submitting = Submitting.Google),
    "Crear cuenta" to AuthUiState.Form(mode = AuthMode.SignUp),
    "Crear cuenta in flight" to AuthUiState.Form(mode = AuthMode.SignUp, submitting = Submitting.Email),
    "email refused" to failedForm(AuthFailurePlace.Email, "Revisa el correo — no parece válido"),
    "password refused" to
        failedForm(AuthFailurePlace.Password, "Esa contraseña es muy débil. Combina letras, números y símbolos"),
    "pair refused" to
        failedForm(AuthFailurePlace.EmailAndPassword, ValidationCode.CredentialsMismatch.toUserMessage()),
    "Entrar failed" to
        failedForm(
            AuthFailurePlace.SubmitButton,
            ValidationCode.TooManyAttempts.toUserMessage(),
        ),
    "Crear cuenta failed" to
        failedForm(AuthFailurePlace.SubmitButton, AuthMessage.AccountNotCreated.text, mode = AuthMode.SignUp),
    "Google failed" to failedForm(AuthFailurePlace.GoogleButton, AuthMessage.GoogleAccountUnavailable.text),
    "Revisa tu correo" to AuthUiState.CheckEmail(email = "ana.maria.quispe@correo.com"),
    "Revisa tu correo after a refused sign-in" to AuthUiState.CheckEmail(
        email = "ana.maria.quispe@correo.com",
        reason = CheckEmailReason.SignInUnconfirmed,
    ),
    "link being sent" to AuthUiState.CheckEmail(email = "ana@correo.com", isResending = true),
    "link sent again" to AuthUiState.CheckEmail(email = "ana@correo.com", canResend = false),
    "link not sent" to AuthUiState.CheckEmail(
        email = "ana@correo.com",
        resendFailure = AuthMessage.LinkNotSent.text,
        failureCount = 1,
    ),
)

private fun failedForm(place: AuthFailurePlace, message: String, mode: AuthMode = AuthMode.SignIn): AuthUiState.Form =
    AuthUiState.Form(email = "ana@correo.com", mode = mode, failure = AuthFailure(place, message), failureCount = 1)
