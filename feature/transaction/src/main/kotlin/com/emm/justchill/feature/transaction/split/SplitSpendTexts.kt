package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.format.balanceFormatted

internal const val SPLIT_FAILED: String = "No se guardó. Prueba otra vez"

internal const val WHAT_LEAVING_LOSES: String = "Se pierde el reparto. El gasto queda como estaba."

internal const val READER_NAME: String = "Tú"

internal val NameRefusal.message: String
    get() = when (this) {
        NameRefusal.AlreadyIn -> ValidationCode.SplitPersonRepeated.toUserMessage()
        NameRefusal.IsTheReader -> "Tú ya estás en el reparto"
    }

internal val SplitSpendPage.Splitting.amongWhom: String
    get() = when {
        people.isEmpty() -> "¿Con quiénes fue?"
        hasChangedShares -> "Entre ${people.size + 1}, en partes distintas"
        else -> "Entre ${people.size + 1}, en partes iguales"
    }

internal fun SplitSpendPage.Splitting.refusalText(): String? {
    val excess: Money = -split.ownShare
    return if (refusal == ValidationCode.SplitAboveSpend) {
        "Las partes suman ${excess.balanceFormatted()} más que el gasto"
    } else {
        refusal?.toUserMessage()
    }
}

internal fun SplitSpendPage.Splitting.pendingText(): String? =
    if (typed.isPending && typed.refusal == null) "Falta agregar a ${typed.name.trim()}" else null

internal fun SplitSpendPage.Splitting.whatWillHappen(): String {
    val account: String = accountName?.let { name: String -> "de $name " }.orEmpty()
    return "Te van a deber ${lent.balanceFormatted()}. Tu gasto baja a ${ownShare.balanceFormatted()}, " +
        "aunque ${account}salieron ${spend.amount.balanceFormatted()}."
}

internal fun SplitSpendPage.Splitting.wayBack(): String {
    val debts: String = if (people.size == 1) "la deuda" else "las ${people.size} deudas"
    return "No hay Deshacer. Para volver atrás, pon otra vez ${spend.amount.balanceFormatted()} en el gasto " +
        "y borra $debts."
}

internal fun SplitSpendEffect.SplitSaved.notice(): String =
    "Repartiste ${original.balanceFormatted()}. Te deben ${lent.balanceFormatted()}"
