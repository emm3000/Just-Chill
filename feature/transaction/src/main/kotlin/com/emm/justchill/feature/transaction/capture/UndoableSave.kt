package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.feature.transaction.TakenBackMovement

data class UndoableSave(val transactionId: TransactionId, val written: TransactionInsert) {

    fun takenBack(): TakenBackMovement = TakenBackMovement(
        transactionId = transactionId.value,
        type = written.type,
        cents = written.amount.cents,
        accountId = written.accountId.value,
        occurredAt = written.occurredAt,
        note = written.description,
    )
}
