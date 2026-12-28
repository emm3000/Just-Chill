package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.Accounts
import com.emm.justchill.core.database.Categories
import com.emm.justchill.core.database.Transactions

internal data class DeletedTransaction(
    val transaction: Transactions,
    val account: Accounts?,
    val category: Categories?,
    val ledgerStamp: Long,
)
