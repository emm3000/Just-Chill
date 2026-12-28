package com.emm.justchill.core.domain.account

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.shared.error.asDatabaseWrite
import com.emm.justchill.core.domain.transaction.TransactionRepository
import kotlinx.coroutines.flow.first

class DeleteAccountUseCase(
    private val repository: AccountRepository,
    private val transactionRepository: TransactionRepository,
) {

    suspend operator fun invoke(accountId: AccountId): Unit = asDatabaseWrite { deleteUnused(accountId) }

    private suspend fun deleteUnused(accountId: AccountId) {
        ensureNotLastAccount(accountId, repository.all().first())
        val liveTransactions: Long = transactionRepository.countLiveByAccount(accountId)
        if (liveTransactions > 0) {
            throw DomainException.ValidationError(
                "Cannot delete an account with transactions. Delete or move them first.",
                ValidationCode.AccountHasTransactions,
            )
        }
        repository.delete(accountId)
    }
}
