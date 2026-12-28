package com.emm.justchill.feature.auth

enum class AuthMessage {
    SignInRefused,
    DetailsInvalid,
    AccountNotCreated,
    GoogleAccountUnavailable,
    GoogleSignInFailed,
    LinkNotSent,
    ;

    val text: String
        get() = when (this) {
            SignInRefused -> "No pudimos entrar. Intenta de nuevo en un momento"

            DetailsInvalid -> "Revisa el correo y la contraseña. Uno de los dos no es válido"

            AccountNotCreated -> "No pudimos crear tu cuenta. Si ya tienes una, entra. Si no, intenta en un momento"

            GoogleAccountUnavailable ->
                "No encontramos una cuenta de Google en este teléfono. Agrega una en sus ajustes o usa tu correo"

            GoogleSignInFailed -> "No pudimos entrar con Google. Intenta de nuevo"

            LinkNotSent -> "No pudimos mandar el enlace. Intenta de nuevo en un momento"
        }
}
