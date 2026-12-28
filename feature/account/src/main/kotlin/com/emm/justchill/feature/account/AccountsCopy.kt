package com.emm.justchill.feature.account

internal fun movementCountLine(movementCount: Int): String = when (movementCount) {
    0 -> "Sin movimientos"
    1 -> "1 movimiento"
    else -> "$movementCount movimientos"
}

internal fun AccountDeletion.refusalLine(accountName: String): String? = when (this) {
    AccountDeletion.Allowed -> null

    AccountDeletion.RefusedToTheLast -> "No se puede borrar: es la única que tienes. Agrega otra antes."

    is AccountDeletion.RefusedByMovements -> {
        val verb: String = if (movementCount == 1) "dice" else "dicen"
        "No se puede borrar: ${movementCountLine(movementCount)} $verb que pagaste con $accountName."
    }
}

internal fun AccountEditorProblem.nameLine(): String? = when (this) {
    AccountEditorProblem.NameMissing -> "Escribe un nombre"
    AccountEditorProblem.NameTaken -> "Ya tienes una con ese nombre"
    AccountEditorProblem.NameTooLong -> "Caben $ACCOUNT_NAME_MAX_LENGTH caracteres. Lo último no entró."
    is AccountEditorProblem.WriteFailed -> null
}

internal fun AccountEditorProblem.writeLine(): String? = (this as? AccountEditorProblem.WriteFailed)?.message
