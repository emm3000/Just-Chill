package com.emm.justchill.feature.auth

internal val authScreenStates: Map<String, AuthUiState> = mapOf(
    "Entrar" to AuthUiState.Form(),
    "Entrar filled" to AuthUiState.Form(email = "ana@correo.com", password = "clave-segura-1"),
    "Entrar in flight" to AuthUiState.Form(submitting = Submitting.Email),
    "Entrar with Google in flight" to AuthUiState.Form(submitting = Submitting.Google),
    "Crear cuenta" to AuthUiState.Form(mode = AuthMode.SignUp),
    "Crear cuenta in flight" to AuthUiState.Form(mode = AuthMode.SignUp, submitting = Submitting.Email),
    "email refused" to failedForm(AuthFailurePlace.Email, "Ese correo ya tiene una cuenta. Inicia sesión"),
    "password refused" to
        failedForm(AuthFailurePlace.Password, "Esa contraseña es muy débil. Combina letras, números y símbolos"),
    "pair refused" to
        failedForm(AuthFailurePlace.EmailAndPassword, AuthMessage.EmailAndPasswordMismatch.text),
    "Entrar failed" to
        failedForm(
            AuthFailurePlace.SubmitButton,
            "El servidor rechazó la operación — vuelve a intentar más tarde",
        ),
    "Google failed" to failedForm(AuthFailurePlace.GoogleButton, AuthMessage.GoogleAccountUnavailable.text),
    "Revisa tu correo" to AuthUiState.CheckEmail(email = "ana.maria.quispe@correo.com"),
    "link being sent" to AuthUiState.CheckEmail(email = "ana@correo.com", isResending = true),
    "link sent again" to AuthUiState.CheckEmail(email = "ana@correo.com", canResend = false),
    "link not sent" to AuthUiState.CheckEmail(
        email = "ana@correo.com",
        resendFailure = AuthMessage.LinkNotSent.text,
        failureCount = 1,
    ),
)

private fun failedForm(place: AuthFailurePlace, message: String): AuthUiState.Form =
    AuthUiState.Form(email = "ana@correo.com", failure = AuthFailure(place, message), failureCount = 1)
