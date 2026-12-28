package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate

data class MovementEdits(
    val amount: Money? = null,
    val category: CategoryEdit? = null,
    val accountId: AccountId? = null,
    val date: LocalDate? = null,
    val note: String? = null,
)
