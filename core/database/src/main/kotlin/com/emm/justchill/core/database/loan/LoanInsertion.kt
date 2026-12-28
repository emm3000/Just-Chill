package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.LoansQueries
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.loan.Loan

internal fun LoansQueries.insert(loan: Loan, now: Long) {
    insert(
        loanId = loan.id.value,
        personName = loan.personName,
        personKey = loan.personKey,
        principal = loan.principal.cents,
        interestBps = loan.interestBps.toLong(),
        totalDue = loan.totalDue.cents,
        note = loan.note,
        lentAt = loan.lentAt.toOccurredAtText(),
        createdAt = now,
        updatedAt = now,
        direction = loan.direction.name,
    )
}

internal fun LoansQueries.insertOrReplace(loan: Loan, now: Long) {
    insertOrReplace(
        loanId = loan.id.value,
        personName = loan.personName,
        personKey = loan.personKey,
        principal = loan.principal.cents,
        interestBps = loan.interestBps.toLong(),
        totalDue = loan.totalDue.cents,
        note = loan.note,
        lentAt = loan.lentAt.toOccurredAtText(),
        createdAt = now,
        updatedAt = now,
        direction = loan.direction.name,
    )
}
