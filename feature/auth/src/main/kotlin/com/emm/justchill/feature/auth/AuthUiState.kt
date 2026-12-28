package com.emm.justchill.feature.auth

import com.emm.justchill.core.presentation.mvi.UiState

enum class AuthMode { SignIn, SignUp }

enum class Submitting { None, Email, Google }

sealed interface AuthUiState : UiState {

    data class Form(
        val email: String = "",
        val password: String = "",
        val mode: AuthMode = AuthMode.SignIn,
        val submitting: Submitting = Submitting.None,
        val failure: AuthFailure? = null,
        val failureCount: Int = 0,
    ) : AuthUiState {

        val heading: String
            get() = when (mode) {
                AuthMode.SignIn -> "Entra a tu cuenta"
                AuthMode.SignUp -> "Crea tu cuenta"
            }

        val explanation: String
            get() = when (mode) {
                AuthMode.SignIn -> "Sirve para guardar tus copias y traerlas. La app funciona igual sin ella."

                AuthMode.SignUp ->
                    "Sirve para guardar copias de lo que anotas y traerlas a otro teléfono. " +
                        "La app funciona igual sin ella."
            }

        val submitLabel: String
            get() = when (mode) {
                AuthMode.SignIn -> if (isSubmittingEmail) "Entrando…" else "Entrar"
                AuthMode.SignUp -> if (isSubmittingEmail) "Creando…" else "Crear cuenta"
            }

        val toggleLabel: String
            get() = when (mode) {
                AuthMode.SignIn -> "No tengo cuenta"
                AuthMode.SignUp -> "Ya tengo cuenta"
            }

        val isIdle: Boolean
            get() = submitting == Submitting.None

        val isSubmittingEmail: Boolean
            get() = submitting == Submitting.Email

        val emailError: String?
            get() = failureAt(AuthFailurePlace.Email)

        val passwordError: String?
            get() = failureAt(AuthFailurePlace.Password) ?: failureAt(AuthFailurePlace.EmailAndPassword)

        val submitFailure: String?
            get() = failureAt(AuthFailurePlace.SubmitButton)

        val googleFailure: String?
            get() = failureAt(AuthFailurePlace.GoogleButton)

        private fun failureAt(place: AuthFailurePlace): String? = failure?.takeIf { it.place == place }?.message
    }

    data class CheckEmail(
        val email: String,
        val isResending: Boolean = false,
        val canResend: Boolean = true,
        val resendFailure: String? = null,
        val failureCount: Int = 0,
    ) : AuthUiState {

        val explanation: String
            get() = "Te mandamos un enlace a $email. Ábrelo para confirmar tu cuenta. Después vuelve aquí y entra."

        val isResendEnabled: Boolean
            get() = !isResending && canResend

        val resendLabel: String
            get() = if (isResending) "Enviando…" else "Enviar otra vez"

        val resentNotice: String?
            get() = if (canResend) null else "Te lo mandamos otra vez"
    }
}
