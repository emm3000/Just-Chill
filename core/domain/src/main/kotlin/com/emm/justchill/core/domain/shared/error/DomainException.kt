package com.emm.justchill.core.domain.shared.error

sealed class DomainException(message: String, cause: Throwable? = null) : Exception(message, cause) {

    open val isDefect: Boolean get() = false

    class NotFound(entity: String) : DomainException("$entity not found")

    class UndoRefused(entity: String) : DomainException("$entity is no longer as the notice left it")

    class ValidationError(
        message: String,
        val code: ValidationCode = ValidationCode.Unspecified,
        cause: Throwable? = null,
    ) : DomainException(message, cause)

    class DatabaseError(cause: Throwable, override val isDefect: Boolean) :
        DomainException(cause.message ?: "Database error", cause)

    class DatabaseReadError(cause: Throwable, override val isDefect: Boolean) :
        DomainException(cause.message ?: "Database read error", cause)

    class Unknown(cause: Throwable, message: String = cause.message ?: "Unknown error") :
        DomainException(message, cause) {
        override val isDefect: Boolean get() = true
    }

    class SerializationError(cause: Throwable?, message: String = cause?.message ?: "Serialization error") :
        DomainException(message, cause)

    class NoNetwork(cause: Throwable) : DomainException("No network", cause)

    class DriveAccessLost : DomainException("Google does not give access to Drive")

    class DriveFull : DomainException("The Google account has no space left")
}
