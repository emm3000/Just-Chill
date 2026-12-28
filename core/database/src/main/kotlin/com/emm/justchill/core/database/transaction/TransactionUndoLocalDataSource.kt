package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.Categories
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.Transactions
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionInsert
import kotlin.time.Clock

private const val ENTITY: String = "Transaction"

class TransactionUndoLocalDataSource(private val ledger: LedgerDatabase, private val clock: Clock) {

    suspend fun undoSave(transactionId: String, saved: TransactionInsert): Unit = ledger.onIo {
        val now: Long = clock.nowMillis()
        transaction {
            val stored: Transactions? = undoQueries.transactionRow(transactionId).executeAsOneOrNull()
            if (stored == null || !stored.isAsSaved(saved) || !hasLiveParents(stored)) {
                throw DomainException.UndoRefused(ENTITY)
            }
            transactionsQueries.softDelete(deletedAt = now, updatedAt = now, transactionId = transactionId)
        }
    }

    internal suspend fun delete(transactionId: String): DeletedTransaction = ledger.onIo {
        val now: Long = clock.nowMillis()
        transactionWithResult {
            transactionsQueries.find(transactionId).executeAsOneOrNull()
                ?: throw DomainException.NotFound(ENTITY)
            transactionsQueries.softDelete(deletedAt = now, updatedAt = now, transactionId = transactionId)
            readDeleted(transactionId)
        }
    }

    internal suspend fun bringBack(deleted: DeletedTransaction): Unit = ledger.onIo {
        val now: Long = clock.nowMillis()
        val transactionId: String = deleted.transaction.transactionId
        transaction {
            if (readDeleted(transactionId) != deleted) throw DomainException.UndoRefused(ENTITY)
            undoQueries.bringBackTransaction(updatedAt = now, transactionId = transactionId)
        }
    }

    private fun JustChillDatabase.readDeleted(transactionId: String): DeletedTransaction {
        val transaction: Transactions = undoQueries.transactionRow(transactionId).executeAsOne()
        return DeletedTransaction(
            transaction = transaction,
            account = undoQueries.accountRow(transaction.accountId).executeAsOneOrNull(),
            category = categoryOf(transaction),
            ledgerStamp = undoQueries.ledgerStamp().executeAsOne(),
        )
    }

    private fun JustChillDatabase.hasLiveParents(stored: Transactions): Boolean =
        accountsQueries.find(stored.accountId).executeAsOneOrNull() != null && categoryOf(stored)?.deletedAt == null

    private fun JustChillDatabase.categoryOf(stored: Transactions): Categories? =
        stored.categoryId?.let { id: String -> undoQueries.categoryRow(id).executeAsOneOrNull() }
}

private fun Transactions.isAsSaved(saved: TransactionInsert): Boolean = this == copy(
    type = saved.type.name,
    amount = saved.amount.cents,
    description = saved.description,
    occurredAt = saved.occurredAt.toOccurredAtText(),
    categoryId = saved.categoryId?.value,
    accountId = saved.accountId.value,
    updatedAt = createdAt,
    deletedAt = null,
)
