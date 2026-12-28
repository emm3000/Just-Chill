package com.emm.justchill.core.database.split

import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.loan.insert
import com.emm.justchill.core.database.shared.ioDispatcher
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.transaction.asEntity
import com.emm.justchill.core.database.transaction.asExternalModelOrNull
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.transaction.Transaction
import kotlinx.coroutines.withContext
import kotlin.time.Clock

class SpendSplitLocalDataSource(private val database: JustChillDatabase, private val clock: Clock) {

    suspend fun split(spend: Transaction, ownShare: Money, loans: List<Loan>): Unit = withContext(ioDispatcher) {
        val now: Long = clock.nowMillis()
        database.transaction {
            ensureUnchanged(spend)
            database.transactionsQueries.updateAmount(ownShare.cents, now, spend.transactionId.value)
            loans.forEach { loan: Loan -> database.loansQueries.insert(loan, now) }
        }
    }

    private fun ensureUnchanged(spend: Transaction) {
        val stored: Transaction = database.transactionsQueries.find(spend.transactionId.value)
            .executeAsOneOrNull()
            ?.asEntity()
            ?.asExternalModelOrNull()
            ?: throw DomainException.NotFound("Spend")
        if (stored != spend) {
            throw DomainException.ValidationError(
                "The spend is not the one that was split on screen",
                ValidationCode.SpendChangedMeanwhile,
            )
        }
    }
}
