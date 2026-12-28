package com.emm.justchill.core.domain.account

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode

fun List<Account>.hasOneNamed(name: String): Boolean =
    any { account: Account -> account.name.trim().equals(name.trim(), ignoreCase = true) }

internal fun ensureNameIsWritten(name: String) {
    if (name.isBlank()) {
        throw DomainException.ValidationError("Name cannot be empty", ValidationCode.NameRequired)
    }
}

internal fun ensureNameIsFree(name: String, otherAccounts: List<Account>) {
    if (otherAccounts.hasOneNamed(name)) {
        throw DomainException.ValidationError("Another account has this name", ValidationCode.AccountNameTaken)
    }
}
