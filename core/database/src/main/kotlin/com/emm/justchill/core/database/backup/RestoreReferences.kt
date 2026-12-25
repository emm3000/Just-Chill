package com.emm.justchill.core.database.backup

import com.emm.justchill.core.database.JustChillDatabase

internal fun JustChillDatabase.holdsLiveLoan(loanId: String): Boolean =
    loansQueries.byId(loanId).executeAsOneOrNull() != null

internal fun JustChillDatabase.holdsLiveAccount(accountId: String): Boolean =
    accountsQueries.find(accountId).executeAsOneOrNull() != null

internal fun JustChillDatabase.usableCategoryId(categoryId: String?, type: String): String? {
    if (categoryId == null) return null
    val storedType: String? = categoriesQueries.typeOf(categoryId).executeAsOneOrNull()
    return if (storedType == type) categoryId else null
}
