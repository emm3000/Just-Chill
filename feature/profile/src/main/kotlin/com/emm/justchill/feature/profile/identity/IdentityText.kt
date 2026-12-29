package com.emm.justchill.feature.profile.identity

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.error.toUserMessage

internal fun identityPurposeLine(isCloudBackupAvailable: Boolean): String =
    if (isCloudBackupAvailable) "Solo sirve para tu copia" else "La app ya no la necesita"

internal fun identityDeletionLine(isCloudBackupAvailable: Boolean): String = if (isCloudBackupAvailable) {
    "También borra tus copias de la nube"
} else {
    "Borra tu correo y todo lo que guarda tu cuenta"
}

internal fun identityDeletionQuestion(isCloudBackupAvailable: Boolean): String =
    if (isCloudBackupAvailable) "¿Eliminar tu cuenta y tus copias?" else "¿Eliminar tu cuenta?"

internal fun identityDeletionWarning(isCloudBackupAvailable: Boolean): String {
    val whatGoes: String = if (isCloudBackupAvailable) {
        "Se borran de la nube y no se pueden recuperar."
    } else {
        "Se borra con todo lo que guarda y no se puede recuperar."
    }
    return "$whatGoes Lo que tienes en este teléfono se queda aquí."
}

internal fun DomainException.toIdentityMessage(isCloudBackupAvailable: Boolean): String = when {
    isCloudBackupAvailable -> toUserMessage()

    this is DomainException.IdentityNotDeleted -> "No terminamos de eliminar tu cuenta. ${reason.toUserMessage()}"

    this is DomainException.BackupsNotErased && hasErasedSome ->
        "Empezamos a borrar lo que guarda tu cuenta y no terminamos. Tu cuenta no fue eliminada"

    this is DomainException.BackupsNotErased -> "No pudimos eliminar tu cuenta. Inténtalo de nuevo más tarde"

    else -> toUserMessage()
}
