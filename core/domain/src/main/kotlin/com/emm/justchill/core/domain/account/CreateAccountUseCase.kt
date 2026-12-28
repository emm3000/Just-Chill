package com.emm.justchill.core.domain.account

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.error.asDatabaseWrite
import kotlinx.coroutines.flow.first

class CreateAccountUseCase(private val repository: AccountRepository, private val uniqueIdProvider: UniqueIdProvider) {

    suspend operator fun invoke(name: String, type: AccountType = AccountType.Bank): AccountId =
        asDatabaseWrite { createNamed(name.trim(), type) }

    private suspend fun createNamed(name: String, type: AccountType): AccountId {
        ensureNameIsWritten(name)
        ensureNameIsFree(name, otherAccounts = repository.all().first())
        val accountId = AccountId(uniqueIdProvider.id)
        repository.create(AccountUpsert(accountId = accountId, name = name, type = type))
        return accountId
    }
}
