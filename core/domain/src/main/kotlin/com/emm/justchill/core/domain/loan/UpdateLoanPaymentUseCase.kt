package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.ensureNotFutureDated
import com.emm.justchill.core.domain.shared.ensurePositiveAmount
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.shared.error.asDatabaseWrite
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

class UpdateLoanPaymentUseCase(
    private val loanRepository: LoanRepository,
    private val loanPaymentRepository: LoanPaymentRepository,
    private val clock: Clock,
    private val zone: TimeZone,
) {

    suspend operator fun invoke(shown: LoanPayment, update: LoanPaymentUpdate): Unit =
        asDatabaseWrite { updatePayment(shown, update) }

    private suspend fun updatePayment(shown: LoanPayment, update: LoanPaymentUpdate) {
        ensurePositiveAmount(update.amount)
        ensureNotFutureDated(update.paidAt, clock, zone)
        val existing: LoanPayment = requireExistingPayment(shown.id)
        ensureUnchangedSince(shown, existing)
        val loan: Loan = loanRepository.byId(existing.loanId).first() ?: throw DomainException.NotFound("Loan")
        val paidSoFar: Money = loanPaymentRepository.paidSoFar(loan.id)
        val remainingBeforeThis: Money = remaining(loan.totalDue, paidSoFar - existing.amount)
        if (update.amount.cents > remainingBeforeThis.cents) {
            throw DomainException.ValidationError(
                "Payment of ${update.amount.cents} exceeds remaining balance of ${remainingBeforeThis.cents}",
                ValidationCode.PaymentExceedsBalance,
            )
        }
        val loanPayment = LoanPayment(
            id = existing.id,
            loanId = existing.loanId,
            amount = update.amount,
            method = update.method,
            paidAt = update.paidAt,
            note = update.note,
        )
        loanPaymentRepository.update(loanPayment)
    }

    private suspend fun requireExistingPayment(id: LoanPaymentId): LoanPayment =
        loanPaymentRepository.byId(id).first() ?: throw DomainException.NotFound("LoanPayment")
}
