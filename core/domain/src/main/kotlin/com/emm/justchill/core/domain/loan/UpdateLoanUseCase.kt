package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.ensureNotFutureDated
import com.emm.justchill.core.domain.shared.ensurePositiveAmount
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.shared.error.asDatabaseWrite
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

class UpdateLoanUseCase(
    private val loanRepository: LoanRepository,
    private val loanPaymentRepository: LoanPaymentRepository,
    private val clock: Clock,
    private val zone: TimeZone,
) {

    suspend operator fun invoke(shown: Loan, loanUpdate: LoanUpdate): Unit =
        asDatabaseWrite { updateLoan(shown, loanUpdate) }

    private suspend fun updateLoan(shown: Loan, loanUpdate: LoanUpdate) {
        ensurePersonProvided(loanUpdate.personName)
        ensurePositiveAmount(loanUpdate.principal)
        ensureInterestInRange(loanUpdate.interestBps)
        ensureNotFutureDated(loanUpdate.lentAt, clock, zone)
        val existing: Loan = loanRepository.byId(shown.id).first() ?: throw DomainException.NotFound("Loan")
        ensureUnchangedSince(shown, existing)
        val newTotalDue: Money = totalDue(loanUpdate.principal, loanUpdate.interestBps)
        val paidSoFar: Money = loanPaymentRepository.paidSoFar(shown.id)
        if (newTotalDue.cents < paidSoFar.cents) {
            throw DomainException.ValidationError(
                "New total is below what has already been paid",
                ValidationCode.TotalBelowPaid,
            )
        }
        val personName: String = loanUpdate.personName.trim()
        val loan = Loan(
            id = existing.id,
            personName = personName,
            personKey = personKey(personName),
            principal = loanUpdate.principal,
            interestBps = loanUpdate.interestBps,
            totalDue = newTotalDue,
            note = loanUpdate.note,
            lentAt = loanUpdate.lentAt,
            direction = existing.direction,
        )
        loanRepository.update(loan)
    }
}
