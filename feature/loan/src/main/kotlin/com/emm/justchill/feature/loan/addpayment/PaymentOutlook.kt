package com.emm.justchill.feature.loan.addpayment

import com.emm.justchill.core.domain.loan.PersonPayment
import com.emm.justchill.core.domain.shared.Money

sealed interface PaymentOutlook {

    data object Unknown : PaymentOutlook

    data object AskAmount : PaymentOutlook

    data object NothingLeft : PaymentOutlook

    data class AboveBalance(val balance: Money) : PaymentOutlook

    data class Leaves(val left: Money) : PaymentOutlook
}

internal fun PersonPayment?.outlook(): PaymentOutlook = when {
    this == null -> PaymentOutlook.Unknown
    loans.personBalance == Money.Zero -> PaymentOutlook.NothingLeft
    amount == Money.Zero -> PaymentOutlook.AskAmount
    refusal != null -> PaymentOutlook.AboveBalance(loans.personBalance)
    else -> PaymentOutlook.Leaves(loans.personBalance - amount)
}
