package com.emm.justchill.feature.auth

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.presentation.error.toUserMessage

internal fun DomainException.toAuthFailure(by: Submitting, mode: AuthMode): AuthFailure {
    val place: AuthFailurePlace = if (by == Submitting.Google) AuthFailurePlace.GoogleButton else place(mode)
    val message: String = if (this is DomainException.Unauthorized) unauthorizedMessage(place).text else toUserMessage()
    return AuthFailure(place, message)
}

internal fun DomainException.toResendFailure(): String =
    if (this is DomainException.Unauthorized) AuthMessage.LinkNotSent.text else toUserMessage()

private fun DomainException.place(mode: AuthMode): AuthFailurePlace {
    if (this is DomainException.Unauthorized && mode == AuthMode.SignIn) return AuthFailurePlace.EmailAndPassword

    return when ((this as? DomainException.ValidationError)?.code) {
        ValidationCode.EmailInvalid,
        ValidationCode.EmailAlreadyRegistered,
        -> AuthFailurePlace.Email

        ValidationCode.PasswordRequired,
        ValidationCode.PasswordTooShort,
        ValidationCode.PasswordTooWeak,
        -> AuthFailurePlace.Password

        else -> AuthFailurePlace.SubmitButton
    }
}

private fun unauthorizedMessage(place: AuthFailurePlace): AuthMessage = when (place) {
    AuthFailurePlace.GoogleButton -> AuthMessage.GoogleSignInFailed

    AuthFailurePlace.EmailAndPassword -> AuthMessage.EmailAndPasswordMismatch

    AuthFailurePlace.Email,
    AuthFailurePlace.Password,
    AuthFailurePlace.SubmitButton,
    -> AuthMessage.AccountNotCreated
}
