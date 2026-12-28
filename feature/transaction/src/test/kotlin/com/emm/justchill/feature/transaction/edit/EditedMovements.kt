package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionTotals
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

private const val OUTSIDE_THE_EDITOR: String = "the editor never asks for this"

internal class EditedMovements(vararg movements: Transaction) :
    TransactionRepository,
    TransactionUndoRepository {

    val stored: MutableStateFlow<List<Transaction>> = MutableStateFlow(movements.toList())
    val updates: MutableList<TransactionUpdate> = mutableListOf()
    var askedDeletions: Int = 0
        private set
    var isReadable: Boolean = true
    var refusal: DomainException? = null
    var gate: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    override fun observeTotals(): Flow<TransactionTotals> = stored.map { rows: List<Transaction> ->
        if (!isReadable) throw DomainException.DatabaseReadError(IllegalStateException("unreadable"))
        TransactionTotals.Empty.copy(movementCount = rows.size.toLong())
    }

    override suspend fun find(transactionId: TransactionId): Transaction? =
        stored.value.find { it.transactionId == transactionId }

    override suspend fun update(transactionId: TransactionId, transactionUpdate: TransactionUpdate) {
        answerOrRefuse()
        val before: Transaction = find(transactionId) ?: throw DomainException.NotFound("Transaction")
        updates += transactionUpdate
        stored.value = stored.value - before + before.copy(
            type = transactionUpdate.type,
            amount = transactionUpdate.amount,
            description = transactionUpdate.description,
            occurredAt = transactionUpdate.occurredAt,
            accountId = transactionUpdate.accountId,
            categoryId = transactionUpdate.categoryId,
        )
    }

    override suspend fun deleteWithUndo(transactionId: TransactionId): Undo {
        askedDeletions++
        answerOrRefuse()
        val deleted: Transaction = find(transactionId) ?: throw DomainException.NotFound("Transaction")
        stored.value -= deleted
        return Undo { stored.value += deleted }
    }

    private suspend fun answerOrRefuse() {
        gate.await()
        refusal?.let { throw it }
    }

    override suspend fun undoSave(transactionId: TransactionId, saved: TransactionInsert): Unit =
        error(OUTSIDE_THE_EDITOR)

    override suspend fun create(transactionId: TransactionId, transactionInsert: TransactionInsert): Unit =
        error(OUTSIDE_THE_EDITOR)

    override fun allInRange(startInclusive: String, endExclusive: String): Flow<List<Transaction>> =
        error(OUTSIDE_THE_EDITOR)

    override fun fetchAllWithCategory(): Flow<List<TransactionWithCategory>> = error(OUTSIDE_THE_EDITOR)

    override fun fetchAllWithCategoryInRange(
        startInclusive: String,
        endExclusive: String,
    ): Flow<List<TransactionWithCategory>> = error(OUTSIDE_THE_EDITOR)

    override fun observeCategoryUsageCounts(): Flow<Map<CategoryId, Int>> = error(OUTSIDE_THE_EDITOR)

    override suspend fun countLiveByAccount(accountId: AccountId): Long = error(OUTSIDE_THE_EDITOR)

    override suspend fun delete(transactionId: TransactionId): Unit = error(OUTSIDE_THE_EDITOR)

    override fun searchWithCategory(filter: TransactionFilter): Flow<List<TransactionWithCategory>> =
        error(OUTSIDE_THE_EDITOR)
}
