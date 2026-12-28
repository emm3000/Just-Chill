package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate

data class PaymentEdits(
    val amount: Money? = null,
    val method: PaymentMethod? = null,
    val date: LocalDate? = null,
    val note: String? = null,
)

internal fun PaymentEdits.apartFrom(stored: LoanPayment): PaymentEdits = PaymentEdits(
    amount = amount.takeUnless { it == stored.amount },
    method = method.takeUnless { it == stored.method },
    date = date.takeUnless { it == stored.paidAt.date },
    note = note.takeUnless { it == stored.note },
)
