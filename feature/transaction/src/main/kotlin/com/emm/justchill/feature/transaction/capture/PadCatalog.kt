package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.CategoryOrder
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId

sealed interface PadCatalog {

    data object Loading : PadCatalog

    data class Unread(val isRetrying: Boolean) : PadCatalog

    data class Loaded(
        val accounts: List<Account>,
        val lastUsedAccountId: AccountId?,
        val categoryOrders: Map<CategoryType, CategoryOrder>,
    ) : PadCatalog
}
