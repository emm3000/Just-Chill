package com.emm.justchill.feature.loan.addloan

sealed interface AddLoanAttempt {

    data object None : AddLoanAttempt

    data object AmountMissing : AddLoanAttempt

    data object NamedTheReader : AddLoanAttempt

    data object Running : AddLoanAttempt

    data object Failed : AddLoanAttempt

    data object AlreadyNoted : AddLoanAttempt

    data class Done(val loan: SavedLoan) : AddLoanAttempt
}
