package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountMovementCountsRepository
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal class FakeAccounts(vararg stored: Account) :
    AccountRepository,
    AccountMovementCountsRepository {

    val stored: MutableStateFlow<List<Account>> = MutableStateFlow(stored.toList())
    val counts: MutableStateFlow<Map<AccountId, Int>> = MutableStateFlow(emptyMap())
    val isCountReadable: MutableStateFlow<Boolean> = MutableStateFlow(true)
    var canWrite: Boolean = true
    var heldWrite: CompletableDeferred<Unit>? = null
    var countReads: Int = 0
        private set

    override fun all(): Flow<List<Account>> = stored

    override fun movementCounts(): Flow<Map<AccountId, Int>> = flow {
        countReads++
        emitAll(
            isCountReadable.map { isReadable: Boolean ->
                if (!isReadable) throw DomainException.DatabaseReadError(IllegalStateException("disk I/O error"))
                counts.value
            },
        )
    }

    override suspend fun find(accountId: AccountId): Account? =
        stored.first().find { account: Account -> account.accountId == accountId }

    override fun default(): Flow<Account?> = stored.map { accounts: List<Account> -> accounts.firstOrNull() }

    override suspend fun create(account: AccountUpsert): Unit = write { it + account.toAccount() }

    override suspend fun update(accountId: AccountId, account: AccountUpsert): Unit = write { accounts ->
        accounts.map { live: Account -> if (live.accountId == accountId) account.toAccount() else live }
    }

    override suspend fun delete(accountId: AccountId): Unit = write { accounts ->
        accounts.filterNot { live: Account -> live.accountId == accountId }
    }

    private suspend fun write(change: (List<Account>) -> List<Account>) {
        heldWrite?.await()
        if (!canWrite) throw DomainException.DatabaseError(IllegalStateException("disk full"))
        stored.update(change)
    }

    private fun AccountUpsert.toAccount(): Account = Account(accountId, name, type)
}
