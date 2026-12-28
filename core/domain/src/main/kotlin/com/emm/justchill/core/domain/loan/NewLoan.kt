package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.ensureNotFutureDated
import com.emm.justchill.core.domain.shared.ensurePositiveAmount
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

internal fun newLoan(loanInsert: LoanInsert, uniqueIdProvider: UniqueIdProvider, clock: Clock, zone: TimeZone): Loan {
    ensurePersonProvided(loanInsert.personName)
    ensurePositiveAmount(loanInsert.principal)
    ensureInterestInRange(loanInsert.interestBps)
    ensureNotFutureDated(loanInsert.lentAt, clock, zone)
    val personName: String = loanInsert.personName.trim()
    return Loan(
        id = LoanId(uniqueIdProvider.id),
        personName = personName,
        personKey = personKey(personName),
        principal = loanInsert.principal,
        interestBps = loanInsert.interestBps,
        totalDue = totalDue(loanInsert.principal, loanInsert.interestBps),
        note = loanInsert.note,
        lentAt = loanInsert.lentAt,
    )
}
