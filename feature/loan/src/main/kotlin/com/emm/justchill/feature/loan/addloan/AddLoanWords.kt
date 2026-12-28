package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.feature.loan.debtWords

internal val LoanDirection.padLabel: String
    get() = when (this) {
        LoanDirection.Lent -> "Presté"
        LoanDirection.Borrowed -> "Me prestaron"
    }

internal fun SavedLoan.savedWords(): String = "Guardaste ${direction.debtWords(amount, personName)}"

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
