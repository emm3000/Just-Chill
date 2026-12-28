package com.emm.justchill.core.domain.shared.backup.preview

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.Category

data class OnlyOnPhone(
    val movements: Int,
    val debts: Int,
    val payments: Int,
    val accountsMadeByHand: List<Account>,
    val categoriesMadeByHand: List<Category>,
    val monthsWithLimit: Int,
)
