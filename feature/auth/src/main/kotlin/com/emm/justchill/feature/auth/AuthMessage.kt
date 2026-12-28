package com.emm.justchill.feature.auth

enum class AuthMessage {
    EmailAndPasswordMismatch,
    AccountNotCreated,
    GoogleAccountUnavailable,
    GoogleSignInFailed,
    LinkNotSent,
    ;

    val text: String
        get() = when (this) {
            EmailAndPasswordMismatch -> "El correo o la contraseña no coinciden"
            AccountNotCreated -> "No pudimos crear tu cuenta. Intenta de nuevo en un momento"
            GoogleAccountUnavailable -> "No encontramos una cuenta de Google en este teléfono"
            GoogleSignInFailed -> "No pudimos entrar con Google. Intenta de nuevo"
            LinkNotSent -> "No pudimos mandar el enlace. Intenta de nuevo en un momento"
        }
}
