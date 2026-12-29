package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.limit.LeftToSpend
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth

sealed interface LineReference {

    data class MonthBefore(val month: YearMonth, val runningSpend: List<Money>, val difference: Money) : LineReference {

        val hasLine: Boolean
            get() = runningSpend.any { total: Money -> total != Money.Zero }
    }

    data class Limit(private val leftToSpend: LeftToSpend, val perDay: Money?, val isFirstDayOfLedger: Boolean) :
        LineReference {

        val amount: Money
            get() = leftToSpend.limit

        val left: Money
            get() = leftToSpend.amount

        val isOver: Boolean
            get() = leftToSpend.isOverLimit

        val distance: Money
            get() = if (isOver) -left else left
    }

    data class UnreadableLimit(val isRetrying: Boolean, val isFirstDayOfLedger: Boolean) : LineReference

    data object FirstDayOfLedger : LineReference

    data object NothingToCompare : LineReference
}
