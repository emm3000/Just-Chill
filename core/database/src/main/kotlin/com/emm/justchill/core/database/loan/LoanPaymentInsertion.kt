package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.Loan_paymentsQueries
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.loan.LoanPayment

internal fun Loan_paymentsQueries.insert(loanPayment: LoanPayment, now: Long) {
    insert(
        paymentId = loanPayment.id.value,
        loanId = loanPayment.loanId.value,
        amount = loanPayment.amount.cents,
        method = loanPayment.method.name,
        paidAt = loanPayment.paidAt.toOccurredAtText(),
        note = loanPayment.note,
        createdAt = now,
        updatedAt = now,
    )
}
