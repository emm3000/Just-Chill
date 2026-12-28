package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.LoansWithLastPayment
import com.emm.justchill.core.database.shared.toOccurredAtOrNull
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanWithLastPayment
import com.emm.justchill.core.domain.shared.Money

internal fun LoansWithLastPayment.asLoanWithLastPaymentOrNull(): LoanWithLastPayment? {
    val loan: Loan = asEntity().asExternalModelOrNull() ?: return null
    return LoanWithLastPayment(
        balance = LoanBalance(loan = loan, paidSoFar = Money(paidSoFar)),
        lastPaidOn = lastPaidAt?.toOccurredAtOrNull()?.date,
    )
}

private fun LoansWithLastPayment.asEntity(): LoanEntity = LoanEntity(
    loanId = loanId,
    personName = personName,
    personKey = personKey,
    principal = principal,
    interestBps = interestBps,
    totalDue = totalDue,
    note = note,
    lentAt = lentAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    direction = direction,
)
