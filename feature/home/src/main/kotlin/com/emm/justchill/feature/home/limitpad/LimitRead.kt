package com.emm.justchill.feature.home.limitpad

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth

sealed interface LimitRead {

    data object Loading : LimitRead

    data object Unreadable : LimitRead

    data class Answered(val month: YearMonth, val limit: Money?, val spentMonthBefore: Money) : LimitRead
}
