package com.emm.justchill.core.presentation.error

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
    is DomainException.Unknown -> "Algo se rompió — capaz reinicia la app?"
    is DomainException.SerializationError -> "No pudimos preparar tus datos — intenta de nuevo"
    is DomainException.NoNetwork -> "No hay internet. Revisa tu conexión y prueba otra vez"
    is DomainException.DriveAccessLost -> "Google ya no nos da permiso para guardar en tu Drive. Conéctalo otra vez"
    is DomainException.DriveFull -> "Tu cuenta de Google está llena. Libera espacio y prueba otra vez"
}

@Suppress("CyclomaticComplexMethod")
fun ValidationCode.toUserMessage(): String = when (this) {
    ValidationCode.NameRequired -> "El nombre no puede estar vacío"
    ValidationCode.AccountNameTaken -> "Ya tienes una cuenta con ese nombre"
    ValidationCode.CategoryNameTaken -> "Ya tienes una categoría con ese nombre"
    ValidationCode.CategoryNameReserved -> "«Sin categoría» es para lo que no tiene una. Prueba con otro nombre"
    ValidationCode.AmountMustBePositive -> "El monto debe ser mayor a cero"
    ValidationCode.DateInTheFuture -> "No puedes registrar un movimiento con fecha futura"
    ValidationCode.AccountHasTransactions -> "Esta cuenta tiene movimientos. Bórralos o muévelos antes de eliminarla"
    ValidationCode.LastAccount -> "Es tu única cuenta. Crea otra antes de eliminar esta"
    ValidationCode.BackupFileInvalid -> "El archivo está dañado o no es un respaldo de JustChill"
    ValidationCode.BackupVersionUnsupported -> "Ese respaldo es de una versión que esta app no puede leer"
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
