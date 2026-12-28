package com.emm.justchill.feature.home.limitpad

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.feature.home.ReadFailure

sealed interface LimitRead {

    data object Reading : LimitRead

    data class Unreadable(val failure: ReadFailure) : LimitRead

    data class Answered(val month: YearMonth, val limit: Money?, val spentMonthBefore: Money) : LimitRead
}
