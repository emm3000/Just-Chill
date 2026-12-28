package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.LoanId
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

class CreateLoanUseCase(
    private val loanRepository: LoanRepository,
    private val clock: Clock,
    private val zone: TimeZone,
) {

    suspend operator fun invoke(loanId: LoanId, loanInsert: LoanInsert): Loan {
        val loan: Loan = newLoan(loanId, loanInsert, clock, zone)
        loanRepository.create(loan)
        return loan
    }
}
