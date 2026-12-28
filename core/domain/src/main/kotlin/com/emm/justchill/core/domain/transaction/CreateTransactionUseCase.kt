package com.emm.justchill.core.domain.transaction

import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.ensureNotFutureDated
import com.emm.justchill.core.domain.shared.ensurePositiveAmount
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

class CreateTransactionUseCase(
    private val transactionRepository: TransactionRepository,
    private val clock: Clock,
    private val zone: TimeZone,
) {

    suspend operator fun invoke(transactionId: TransactionId, transactionInsert: TransactionInsert) {
        ensurePositiveAmount(transactionInsert.amount)
        ensureNotFutureDated(transactionInsert.occurredAt, clock, zone)
        transactionRepository.create(transactionId, transactionInsert)
    }
}
