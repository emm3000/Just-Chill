package com.emm.justchill.feature.auth

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.presentation.error.toUserMessage

internal fun DomainException.toAuthFailure(by: Submitting, mode: AuthMode): AuthFailure {
    if (by == Submitting.Google) return AuthFailure(AuthFailurePlace.GoogleButton, googleMessage())

    return AuthFailure(place(), formMessage(mode))
}

internal fun DomainException.toResendFailure(): String =
    if (isUnexplained || validationCode == ValidationCode.Unspecified) AuthMessage.LinkNotSent.text else toUserMessage()

internal val DomainException.validationCode: ValidationCode?
    get() = (this as? DomainException.ValidationError)?.code

private val DomainException.isUnexplained: Boolean
    get() = this is DomainException.Unauthorized || this is DomainException.RemoteRejected

private fun DomainException.formMessage(mode: AuthMode): String = when {
    isUnexplained -> mode.refusal.text
    validationCode == ValidationCode.Unspecified -> AuthMessage.DetailsInvalid.text
    else -> toUserMessage()
}

private fun DomainException.googleMessage(): String {
    val isSaidAsItIs: Boolean = when (validationCode) {
        null -> !isUnexplained

        ValidationCode.GoogleTokenInvalid,
        ValidationCode.TooManyAttempts,
        -> true

        else -> false
    }
    return if (isSaidAsItIs) toUserMessage() else AuthMessage.GoogleSignInFailed.text
}

private fun DomainException.place(): AuthFailurePlace = when (validationCode) {
    ValidationCode.EmailInvalid -> AuthFailurePlace.Email

    ValidationCode.PasswordRequired,
    ValidationCode.PasswordTooShort,
    ValidationCode.PasswordTooWeak,
    -> AuthFailurePlace.Password

    ValidationCode.CredentialsMismatch -> AuthFailurePlace.EmailAndPassword

    else -> AuthFailurePlace.SubmitButton
}

private val AuthMode.refusal: AuthMessage
    get() = when (this) {
        AuthMode.SignIn -> AuthMessage.SignInRefused
        AuthMode.SignUp -> AuthMessage.AccountNotCreated
    }
