package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.shared.Money

internal fun List<LoanPayment>.totalPaid(): Money =
    fold(Money.Zero) { paid: Money, payment: LoanPayment -> paid + payment.amount }
