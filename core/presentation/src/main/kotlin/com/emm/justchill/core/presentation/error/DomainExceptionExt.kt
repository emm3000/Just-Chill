package com.emm.justchill.core.presentation.error

import com.emm.justchill.core.domain.auth.MIN_SIGNUP_PASSWORD_LENGTH
import com.emm.justchill.core.domain.loan.MAX_INTEREST_BPS
import com.emm.justchill.core.domain.loan.MIN_INTEREST_BPS
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode

private const val BPS_PER_PERCENT = 100
private const val MIN_INTEREST_PERCENT = MIN_INTEREST_BPS / BPS_PER_PERCENT
private const val MAX_INTEREST_PERCENT = MAX_INTEREST_BPS / BPS_PER_PERCENT

fun DomainException.toUserMessage(): String = when (this) {
    is DomainException.NotFound -> "No encontré eso"

    is DomainException.UndoRefused -> "Esto cambió después. Ya no se puede deshacer"

    is DomainException.ValidationError -> code.toUserMessage()

    is DomainException.DatabaseError -> "Hubo un problema guardando tu data"

    is DomainException.DatabaseReadError -> "No pudimos leer tu data"

    is DomainException.Unauthorized -> "Credenciales incorrectas o sesión expirada"

    is DomainException.Busy -> "Hay otra operación en curso — espera un momento e intenta de nuevo"

    is DomainException.NetworkUnavailable -> "Sin conexión — revisa tu internet"

    is DomainException.RemoteRejected -> "El servidor rechazó la operación — vuelve a intentar más tarde"

    is DomainException.BackupsNotErased -> toEraseMessage()

    is DomainException.IdentityNotDeleted ->
        "Tus copias ya no están en la nube, pero no pudimos eliminar tu cuenta. ${reason.toUserMessage()}"

    is DomainException.Unknown -> "Algo se rompió — capaz reinicia la app?"

    is DomainException.SerializationError -> "No pudimos preparar tus datos — intenta de nuevo"
}

@Suppress("CyclomaticComplexMethod")
fun ValidationCode.toUserMessage(): String = when (this) {
    ValidationCode.NameRequired -> "El nombre no puede estar vacío"
    ValidationCode.AccountNameTaken -> "Ya tienes una cuenta con ese nombre"
    ValidationCode.CategoryNameTaken -> "Ya tienes una categoría con ese nombre"
    ValidationCode.CategoryNameReserved -> "«Sin categoría» es para lo que no tiene una. Prueba con otro nombre"
    ValidationCode.AccountRequired -> "Selecciona una cuenta"
    ValidationCode.AmountRequired -> "Ingresa un monto"
    ValidationCode.AmountMustBePositive -> "El monto debe ser mayor a cero"
    ValidationCode.DateInTheFuture -> "No puedes registrar un movimiento con fecha futura"
    ValidationCode.AccountHasTransactions -> "Esta cuenta tiene movimientos. Bórralos o muévelos antes de eliminarla"
    ValidationCode.LastAccount -> "Es tu única cuenta. Crea otra antes de eliminar esta"
    ValidationCode.EmailInvalid -> "Revisa el correo — no parece válido"
    ValidationCode.EmailNotConfirmed -> "Falta confirmar tu correo. Abre el enlace que te mandamos"
    ValidationCode.CredentialsMismatch -> "El correo o la contraseña no coinciden"
    ValidationCode.TooManyAttempts -> "Van muchos intentos seguidos. Espera unos minutos y vuelve a intentar"
    ValidationCode.PasswordRequired -> "Ingresa tu contraseña"
    ValidationCode.PasswordTooShort -> "La contraseña necesita al menos $MIN_SIGNUP_PASSWORD_LENGTH caracteres"
    ValidationCode.PasswordTooWeak -> "Esa contraseña es muy débil. Combina letras, números y símbolos"
    ValidationCode.PasswordUnchanged -> "La contraseña nueva es igual a la anterior"
    ValidationCode.GoogleTokenInvalid -> "No pudimos validar tu cuenta de Google — intenta de nuevo"
    ValidationCode.BackupFileInvalid -> "El archivo está dañado o no es un respaldo de JustChill"
    ValidationCode.BackupVersionUnsupported -> "Ese respaldo es de una versión que esta app no puede leer"
    ValidationCode.BackupUploadUnverified -> "No pudimos verificar tu respaldo en la nube — intenta de nuevo"
    ValidationCode.PersonRequired -> "Escribe el nombre de la persona"
    ValidationCode.InterestOutOfRange -> "El interés debe estar entre $MIN_INTEREST_PERCENT% y $MAX_INTEREST_PERCENT%"
    ValidationCode.PaymentExceedsBalance -> "El abono es mayor que lo que falta pagar"
    ValidationCode.TotalBelowPaid -> "El nuevo total es menor de lo que ya se pagó"
    ValidationCode.LoansChangedMeanwhile -> "Las deudas cambiaron mientras anotabas. Revisa a dónde va el pago"
    ValidationCode.LoanAlreadyNoted -> "Ya habías anotado esta deuda"
    ValidationCode.MovementAlreadyNoted -> "Ya habías anotado este movimiento"
    ValidationCode.PaymentAlreadyNoted -> "Ya habías anotado este pago"
    ValidationCode.OnlySpendsAreSplit -> "Solo puedes repartir un gasto"
    ValidationCode.SplitWithoutPeople -> "Agrega a quienes te deben su parte"
    ValidationCode.SplitPersonRepeated -> "Esa persona ya está en el reparto"
    ValidationCode.SplitShareMustBePositive -> "Cada parte debe ser mayor a cero"
    ValidationCode.SplitAboveSpend -> "Las partes suman más que el gasto"
    ValidationCode.SplitWithoutOwnShare -> "Tu parte no puede quedar en cero"
    ValidationCode.SpendChangedMeanwhile -> "El gasto cambió mientras lo repartías. Revisa las partes"
    ValidationCode.MonthlyLimitOutOfRange -> "El límite va de S/ 1 a S/ 9,999,999, en soles enteros"
    ValidationCode.Unspecified -> "Algo no cuadra con los datos"
}

private fun DomainException.BackupsNotErased.toEraseMessage(): String = if (hasErasedSome) {
    "Empezamos a borrar tus copias de la nube y no terminamos. Tu cuenta no fue eliminada"
} else {
    "No pudimos borrar tus copias de la nube. Tu cuenta no fue eliminada"
}
