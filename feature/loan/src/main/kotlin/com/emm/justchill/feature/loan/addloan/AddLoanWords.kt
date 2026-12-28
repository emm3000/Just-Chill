package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.feature.loan.bpsToPercentText

internal const val OTHER_PERSON_LABEL: String = "Otra persona"

internal val LoanDirection.padLabel: String
    get() = when (this) {
        LoanDirection.Lent -> "Presté"
        LoanDirection.Borrowed -> "Me prestaron"
    }

internal val LoanDirection.otherPersonQuestion: String
    get() = when (this) {
        LoanDirection.Lent -> "¿A quién le prestaste?"
        LoanDirection.Borrowed -> "¿Quién te prestó?"
    }

internal fun LoanDirection.saveWords(amount: Money, personName: String): String =
    "Guardar ${debtWords(amount, personName)}"

internal fun SavedLoan.savedWords(): String = "Guardaste ${direction.debtWords(amount, personName)}"

private fun LoanDirection.debtWords(amount: Money, personName: String): String = when (this) {
    LoanDirection.Lent -> "${amount.balanceFormatted()} que le prestaste a $personName"
    LoanDirection.Borrowed -> "${amount.balanceFormatted()} que te prestó $personName"
}

internal fun AddLoanPrompt.textFor(direction: LoanDirection): String = when (this) {
    AddLoanPrompt.AskAmount, AddLoanPrompt.AmountMissing -> "¿Cuánto fue?"

    AddLoanPrompt.SaveFailed -> "No se guardó. Toca a la persona otra vez"

    AddLoanPrompt.AlreadyNoted -> "Ya la habías anotado. Toca para anotar otra"

    AddLoanPrompt.AskPerson -> when (direction) {
        LoanDirection.Lent -> "¿A quién? Toca y queda guardado"
        LoanDirection.Borrowed -> "¿Quién te prestó? Toca y queda guardado"
    }

    AddLoanPrompt.AskPersonAgain -> when (direction) {
        LoanDirection.Lent -> "Ya no está guardado. ¿A quién fue?"
        LoanDirection.Borrowed -> "Ya no está guardado. ¿Quién te prestó?"
    }
}

internal val TypedInterest.percentLabel: String?
    get() = if (bps == 0) null else "${bpsToPercentText(bps)}%"
