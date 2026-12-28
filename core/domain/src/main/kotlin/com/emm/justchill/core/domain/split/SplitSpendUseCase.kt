package com.emm.justchill.core.domain.split

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.loan.newLoan
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

private const val NO_INTEREST_BPS: Int = 0

class SplitSpendUseCase(
    private val spendSplitRepository: SpendSplitRepository,
    private val uniqueIdProvider: UniqueIdProvider,
    private val clock: Clock,
    private val zone: TimeZone,
) {

    suspend operator fun invoke(split: SpendSplit) {
        val refusal: ValidationCode? = split.refusal
        if (refusal != null) throw DomainException.ValidationError("The spend cannot be split: $refusal", refusal)

        val loans: List<Loan> = split.shares.map { share: PersonShare ->
            newLoan(LoanId(uniqueIdProvider.id), split.loanOf(share), clock, zone)
        }
        spendSplitRepository.split(split.spend, split.ownShare, loans)
    }

    private fun SpendSplit.loanOf(share: PersonShare): LoanInsert = LoanInsert(
        direction = LoanDirection.Lent,
        personName = share.personName,
        principal = share.amount,
        interestBps = NO_INTEREST_BPS,
        note = loanNote,
        lentAt = spend.occurredAt,
    )
}
