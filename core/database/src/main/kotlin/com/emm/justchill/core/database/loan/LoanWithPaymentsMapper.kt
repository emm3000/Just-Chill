package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.LoansWithPayments
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.shared.Money

internal fun List<LoansWithPayments>.asLoansWithPayments(): List<LoanWithPayments> =
    groupBy { row: LoansWithPayments -> row.loanId }.values.mapNotNull { rowsOfLoan -> rowsOfLoan.asLoanOrNull() }

private fun List<LoansWithPayments>.asLoanOrNull(): LoanWithPayments? {
    val loan: Loan = first().asLoanEntity().asExternalModelOrNull() ?: return null
    return LoanWithPayments(
        balance = LoanBalance(loan = loan, paidSoFar = Money(sumOf { row -> row.paymentAmount ?: 0L })),
        payments = mapNotNull { row -> row.asPaymentEntityOrNull()?.asExternalModelOrNull() },
    )
}

private fun LoansWithPayments.asLoanEntity(): LoanEntity = LoanEntity(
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

private fun LoansWithPayments.asPaymentEntityOrNull(): LoanPaymentEntity? = LoanPaymentEntity(
    paymentId = paymentId ?: return null,
    loanId = loanId,
    amount = paymentAmount ?: return null,
    method = paymentMethod ?: return null,
    paidAt = paidAt ?: return null,
    note = paymentNote ?: return null,
    createdAt = paymentCreatedAt ?: return null,
    updatedAt = paymentUpdatedAt ?: return null,
)
