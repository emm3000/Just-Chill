package com.emm.justchill.core.domain.account

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.error.asDatabaseWrite
import kotlinx.coroutines.flow.first

class CreateAccountUseCase(private val repository: AccountRepository, private val uniqueIdProvider: UniqueIdProvider) {

    suspend operator fun invoke(name: String, type: AccountType = AccountType.Bank): Unit =
        asDatabaseWrite { createNamed(name.trim(), type) }

    private suspend fun createNamed(name: String, type: AccountType) {
        ensureNameIsWritten(name)
        ensureNameIsFree(name, otherAccounts = repository.all().first())
        repository.create(AccountUpsert(accountId = AccountId(uniqueIdProvider.id), name = name, type = type))
    }
}
