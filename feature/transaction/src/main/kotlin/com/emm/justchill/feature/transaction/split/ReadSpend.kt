package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.transaction.Transaction

internal data class ReadSpend(
    val stored: Transaction?,
    val accounts: List<Account>,
    val categories: List<Category>,
    val balances: List<DirectedPersonBalance>,
)
