package com.emm.justchill.core.domain.shared.error

sealed class DomainException(message: String, cause: Throwable? = null) : Exception(message, cause) {

    class NotFound(entity: String) : DomainException("$entity not found")

    class UndoRefused(entity: String) : DomainException("$entity is no longer as the notice left it")

    class ValidationError(
        message: String,
        val code: ValidationCode = ValidationCode.Unspecified,
        cause: Throwable? = null,
    ) : DomainException(message, cause)

    class DatabaseError(cause: Throwable) : DomainException(cause.message ?: "Database error", cause)

    class DatabaseReadError(cause: Throwable) : DomainException(cause.message ?: "Database read error", cause)

    class Unauthorized(message: String, cause: Throwable? = null) : DomainException(message, cause)

    class Busy(message: String, cause: Throwable? = null) : DomainException(message, cause)

    class NetworkUnavailable(cause: Throwable, message: String = cause.message ?: "Network unavailable") :
        DomainException(message, cause)

    class RemoteRejected(message: String, val statusCode: Int, cause: Throwable) : DomainException(message, cause)

    class BackupsNotErased(
        val failedCount: Int,
        val hasErasedSome: Boolean,
        message: String = "$failedCount cloud backup objects survived the erase sweep",
        cause: Throwable? = null,
    ) : DomainException(message, cause)

    class IdentityNotDeleted(val reason: DomainException) :
        DomainException("The cloud backups were erased, but the account was not deleted", reason)

    class Unknown(cause: Throwable, message: String = cause.message ?: "Unknown error") :
        DomainException(message, cause)

    class SerializationError(cause: Throwable?, message: String = cause?.message ?: "Serialization error") :
        DomainException(message, cause)
}
