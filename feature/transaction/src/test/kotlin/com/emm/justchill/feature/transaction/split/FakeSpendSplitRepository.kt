package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.split.SpendSplitRepository
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.feature.transaction.edit.EditedMovements
import kotlinx.coroutines.CompletableDeferred

internal class FakeSpendSplitRepository(private val movements: EditedMovements) : SpendSplitRepository {

    val written: MutableList<WrittenSplit> = mutableListOf()
    var refusal: DomainException? = null
    var gate: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    override suspend fun split(spend: Transaction, ownShare: Money, loans: List<Loan>) {
        gate.await()
        val stored: Transaction? = movements.find(spend.transactionId)
        (refusal ?: refusalOver(stored, spend))?.let { throw it }
        written += WrittenSplit(ownShare, loans)
        movements.stored.value = movements.stored.value - spend + spend.copy(amount = ownShare)
    }

    private fun refusalOver(stored: Transaction?, spend: Transaction): DomainException? = when (stored) {
        null -> DomainException.NotFound("Spend")
        spend -> null
        else -> DomainException.ValidationError("stale", ValidationCode.SpendChangedMeanwhile)
    }

    data class WrittenSplit(val ownShare: Money, val loans: List<Loan>)
}
