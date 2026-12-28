package com.emm.justchill.feature.profile.identity

import com.emm.justchill.core.domain.auth.SignOutResult
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.error.toUserMessage

sealed interface IdentityNotice {
    data object SessionClosed : IdentityNotice
    data object SessionClosedLocallyOnly : IdentityNotice
    data object IdentityDeleted : IdentityNotice
    data class NotDone(val error: DomainException) : IdentityNotice
}

internal fun SignOutResult.toNotice(): IdentityNotice = when (this) {
    SignOutResult.Revoked -> IdentityNotice.SessionClosed
    SignOutResult.LocalOnly -> IdentityNotice.SessionClosedLocallyOnly
}

internal fun IdentityNotice.toText(): String = when (this) {
    IdentityNotice.SessionClosed -> "Sesión cerrada. Tus datos siguen en este teléfono."

    IdentityNotice.SessionClosedLocallyOnly ->
        "Sesión cerrada en este teléfono. No llegamos al servidor, así que tu acceso sigue activo hasta que " +
            "venza. Tus datos siguen aquí."

    IdentityNotice.IdentityDeleted -> "Cuenta eliminada. Tus datos siguen en este teléfono."

    is IdentityNotice.NotDone -> error.toUserMessage()
}
