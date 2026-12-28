package com.emm.justchill.core.database.loan

import com.emm.justchill.core.database.LoansQueries
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.loan.Loan

internal fun LoansQueries.rewriteUntouched(loan: Loan, now: Long): Long = rewriteUntouched(
    personName = loan.personName,
    personKey = loan.personKey,
    principal = loan.principal.cents,
    interestBps = loan.interestBps.toLong(),
    totalDue = loan.totalDue.cents,
    note = loan.note,
    lentAt = loan.lentAt.toOccurredAtText(),
    direction = loan.direction.name,
    now = now,
    loanId = loan.id.value,
).value
