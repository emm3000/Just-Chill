package com.emm.justchill.core.domain.account

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.error.asDatabaseWrite
import kotlinx.coroutines.flow.first

class UpdateAccountUseCase(private val repository: AccountRepository) {

    suspend operator fun invoke(accountId: AccountId, account: AccountUpsert): Unit =
        asDatabaseWrite { updateNamed(accountId, account.copy(name = account.name.trim())) }

    private suspend fun updateNamed(accountId: AccountId, account: AccountUpsert) {
        ensureNameIsWritten(account.name)
        val (stored: List<Account>, others: List<Account>) =
            repository.all().first().partition { live: Account -> live.accountId == accountId }
        val keepsItsName: Boolean = stored.any { live: Account -> live.name.trim() == account.name }
        if (!keepsItsName) ensureNameIsFree(account.name, others)
        repository.update(accountId, account)
    }
}
