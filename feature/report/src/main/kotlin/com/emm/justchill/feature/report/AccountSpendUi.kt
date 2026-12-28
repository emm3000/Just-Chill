package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.Money

data class AccountSpendUi(val name: String, val type: AccountType?, val spend: Money, val spendCount: Int) {

    val countText: String
        get() = movementCountText(spendCount)
}
