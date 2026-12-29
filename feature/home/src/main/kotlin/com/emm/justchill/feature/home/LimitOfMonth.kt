package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth

internal sealed interface LimitOfMonth {

    data class Answered(val month: YearMonth, val amount: Money?, val canBeOffered: Boolean) : LimitOfMonth

    data class Unreadable(val isRetrying: Boolean = false) : LimitOfMonth
}

internal fun LimitOfMonth.answersFor(month: YearMonth): Boolean = when (this) {
    is LimitOfMonth.Answered -> this.month == month
    is LimitOfMonth.Unreadable -> true
}
