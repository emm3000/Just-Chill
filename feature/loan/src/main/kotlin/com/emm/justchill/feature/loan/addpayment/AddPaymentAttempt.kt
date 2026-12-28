package com.emm.justchill.feature.loan.addpayment

import com.emm.justchill.core.domain.loan.LoansWithPerson

sealed interface AddPaymentAttempt {

    data object None : AddPaymentAttempt

    data class Running(val shownLoans: LoansWithPerson) : AddPaymentAttempt

    data object Failed : AddPaymentAttempt

    data object LoansChanged : AddPaymentAttempt

    data class AlreadyNoted(val canNoteAnother: Boolean) : AddPaymentAttempt

    data class Done(val payment: SavedPayment, val shownLoans: LoansWithPerson?) : AddPaymentAttempt
}
