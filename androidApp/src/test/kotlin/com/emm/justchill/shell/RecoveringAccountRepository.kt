package com.emm.justchill.shell

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.testing.RecoveringRead
import kotlinx.coroutines.flow.Flow

internal class RecoveringAccountRepository(private val accounts: RecoveringRead<List<Account>>) :
    AccountRepository by UnwritableAccountRepository() {

    override fun all(): Flow<List<Account>> = accounts.read()
}
