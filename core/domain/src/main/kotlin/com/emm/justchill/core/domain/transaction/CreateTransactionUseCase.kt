package com.emm.justchill.core.domain.transaction

import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.ensureNotFutureDated
import com.emm.justchill.core.domain.shared.ensurePositiveAmount
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

class CreateTransactionUseCase(
    private val transactionRepository: TransactionRepository,
    private val uniqueIdProvider: UniqueIdProvider,
    private val clock: Clock,
    private val zone: TimeZone,
) {

    suspend operator fun invoke(transactionInsert: TransactionInsert): TransactionId {
        ensurePositiveAmount(transactionInsert.amount)
        ensureNotFutureDated(transactionInsert.occurredAt, clock, zone)
        val transactionId: TransactionId = TransactionId(uniqueIdProvider.id)
        transactionRepository.create(transactionId, transactionInsert)
        return transactionId
    }
}
