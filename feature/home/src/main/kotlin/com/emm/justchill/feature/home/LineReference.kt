package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth

sealed interface LineReference {

    data class MonthBefore(val month: YearMonth, val runningSpend: List<Money>, val difference: Money) : LineReference {

        val hasLine: Boolean
            get() = runningSpend.any { total: Money -> total != Money.Zero }
    }

    data class Limit(val amount: Money, val left: Money, val perDay: Money?, val isFirstDayOfLedger: Boolean) :
        LineReference {

        val isOver: Boolean
            get() = left.cents < 0L

        val distance: Money
            get() = if (isOver) -left else left
    }

    data object FirstDayOfLedger : LineReference

    data object NothingToCompare : LineReference
}
