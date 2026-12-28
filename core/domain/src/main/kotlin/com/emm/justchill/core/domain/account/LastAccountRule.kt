package com.emm.justchill.core.domain.account

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode

fun ensureNotLastAccount(accountId: AccountId, liveAccounts: List<Account>) {
    if (liveAccounts.singleOrNull()?.accountId == accountId) {
        throw DomainException.ValidationError("Cannot delete the last account", ValidationCode.LastAccount)
    }
}
