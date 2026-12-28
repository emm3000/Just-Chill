package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.BalancesByPerson
import com.emm.justchill.core.database.Loans
import com.emm.justchill.core.database.LoansWithBalance
import com.emm.justchill.core.database.shared.enumValueOrNull
import com.emm.justchill.core.database.shared.toOccurredAtOrNull
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.loan.remaining
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDateTime

fun Loans.asEntity() = LoanEntity(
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

fun List<Loans>.asEntity() = map(Loans::asEntity)

fun LoanEntity.asExternalModelOrNull(): Loan? {
    val parsedLentAt: LocalDateTime? = lentAt.toOccurredAtOrNull()
    val parsedDirection: LoanDirection? = enumValueOrNull<LoanDirection>(direction)
    return if (parsedLentAt == null || parsedDirection == null) {
        null
    } else {
        Loan(
            id = LoanId(loanId),
            personName = personName,
            personKey = personKey,
            principal = Money(principal),
            interestBps = interestBps.toInt(),
            totalDue = Money(totalDue),
            note = note,
            lentAt = parsedLentAt,
            direction = parsedDirection,
        )
    }
}

fun List<LoanEntity>.asExternalModel() = mapNotNull(LoanEntity::asExternalModelOrNull)

fun BalancesByPerson.asExternalModel() = PersonBalance(
    personKey = personKey,
    personName = personName,
    remaining = remaining(totalDue = Money(totalDue), paidSoFar = Money(paidSoFar)),
)

fun LoansWithBalance.asEntity() = LoanEntity(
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

fun LoansWithBalance.asExternalModelOrNull(): LoanBalance? {
    val loan = asEntity().asExternalModelOrNull() ?: return null
    return LoanBalance(loan = loan, paidSoFar = Money(paidSoFar))
}

fun List<LoansWithBalance>.asLoanBalances() = mapNotNull(LoansWithBalance::asExternalModelOrNull)
