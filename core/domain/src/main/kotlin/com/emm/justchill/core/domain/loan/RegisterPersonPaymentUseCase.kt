package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.ensureNotFutureDated
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

class RegisterPersonPaymentUseCase(
    private val personPaymentRepository: PersonPaymentRepository,
    private val uniqueIdProvider: UniqueIdProvider,
    private val clock: Clock,
    private val zone: TimeZone,
) {

    suspend operator fun invoke(paymentId: LoanPaymentId, insert: PersonPaymentInsert): List<LoanPayment> {
        val refusal: ValidationCode? = insert.payment.refusal
        if (refusal != null) throw DomainException.ValidationError("The payment cannot be saved: $refusal", refusal)
        ensureNotFutureDated(insert.paidAt, clock, zone)

        val loanPayments: List<LoanPayment> = insert.payment.parts.mapIndexed { index: Int, part: PaymentPart ->
            LoanPayment(
                id = if (index == 0) paymentId else LoanPaymentId(uniqueIdProvider.id),
                loanId = part.loan.id,
                amount = part.amount,
                method = insert.method,
                paidAt = insert.paidAt,
                note = insert.note,
            )
        }
        personPaymentRepository.createTogether(loanPayments, shownLoans = insert.payment.loans)
        return loanPayments
    }
}
