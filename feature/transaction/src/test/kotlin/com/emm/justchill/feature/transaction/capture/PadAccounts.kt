package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class PadAccounts(private val accounts: MutableStateFlow<List<Account>>) : AccountRepository {

    var refusals: Int = 0
    var gate: CompletableDeferred<Unit> = CompletableDeferred(Unit)

    override fun all(): Flow<List<Account>> = accounts

    override suspend fun find(accountId: AccountId): Account? = error(OUTSIDE_THE_PAD)

    override fun default(): Flow<Account?> = error(OUTSIDE_THE_PAD)

    override suspend fun create(account: AccountUpsert) {
        gate.await()
        if (refusals > 0) {
            refusals--
            throw DomainException.Busy("locked")
        }
        accounts.value += Account(account.accountId, account.name, account.type)
    }

    override suspend fun update(accountId: AccountId, account: AccountUpsert): Unit = error(OUTSIDE_THE_PAD)

    override suspend fun delete(accountId: AccountId): Unit = error(OUTSIDE_THE_PAD)
}
