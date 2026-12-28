package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.UniqueIdProvider
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

class CreateLoanUseCase(
    private val loanRepository: LoanRepository,
    private val uniqueIdProvider: UniqueIdProvider,
    private val clock: Clock,
    private val zone: TimeZone,
) {

    suspend operator fun invoke(loanInsert: LoanInsert) {
        loanRepository.create(newLoan(loanInsert, uniqueIdProvider, clock, zone))
    }
}
