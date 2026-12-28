package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.Categories
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.Transactions
import com.emm.justchill.core.database.UndoQueries
import com.emm.justchill.core.database.shared.ioDispatcher
import com.emm.justchill.core.database.shared.nowMillis
import com.emm.justchill.core.database.shared.toOccurredAtText
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionInsert
import kotlinx.coroutines.withContext
import kotlin.time.Clock

private const val ENTITY: String = "Transaction"

class TransactionUndoLocalDataSource(private val database: JustChillDatabase, private val clock: Clock) {

    private val uq: UndoQueries
        get() = database.undoQueries

    suspend fun undoSave(transactionId: String, saved: TransactionInsert): Unit = withContext(ioDispatcher) {
        val now: Long = clock.nowMillis()
        database.transaction {
            val stored: Transactions? = uq.transactionRow(transactionId).executeAsOneOrNull()
            if (stored == null || !stored.isAsSaved(saved) || !stored.hasLiveParents()) {
                throw DomainException.UndoRefused(ENTITY)
            }
            database.transactionsQueries.softDelete(deletedAt = now, updatedAt = now, transactionId = transactionId)
        }
    }

    internal suspend fun delete(transactionId: String): DeletedTransaction = withContext(ioDispatcher) {
        val now: Long = clock.nowMillis()
        database.transactionWithResult {
            database.transactionsQueries.find(transactionId).executeAsOneOrNull()
                ?: throw DomainException.NotFound(ENTITY)
            database.transactionsQueries.softDelete(deletedAt = now, updatedAt = now, transactionId = transactionId)
            readDeleted(transactionId)
        }
    }

    internal suspend fun bringBack(deleted: DeletedTransaction): Unit = withContext(ioDispatcher) {
        val now: Long = clock.nowMillis()
        val transactionId: String = deleted.transaction.transactionId
        database.transaction {
            if (readDeleted(transactionId) != deleted) throw DomainException.UndoRefused(ENTITY)
            uq.bringBackTransaction(updatedAt = now, transactionId = transactionId)
        }
    }

    private fun readDeleted(transactionId: String): DeletedTransaction {
        val transaction: Transactions = uq.transactionRow(transactionId).executeAsOne()
        return DeletedTransaction(
            transaction = transaction,
            account = uq.accountRow(transaction.accountId).executeAsOneOrNull(),
            category = transaction.categoryRow(),
            ledgerStamp = uq.ledgerStamp().executeAsOne(),
        )
    }

    private fun Transactions.hasLiveParents(): Boolean =
        database.accountsQueries.find(accountId).executeAsOneOrNull() != null && categoryRow()?.deletedAt == null

    private fun Transactions.categoryRow(): Categories? =
        categoryId?.let { id: String -> uq.categoryRow(id).executeAsOneOrNull() }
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
