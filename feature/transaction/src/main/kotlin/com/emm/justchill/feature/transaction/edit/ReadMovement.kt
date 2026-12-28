package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.presentation.category.SelectableCategory

internal data class ReadMovement(
    val stored: Transaction?,
    val accounts: List<Account>,
    val categories: List<SelectableCategory>,
)
