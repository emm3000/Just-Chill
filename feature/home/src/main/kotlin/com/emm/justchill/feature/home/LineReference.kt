package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.datetime.LocalDate

sealed interface LineReference {

    data class MonthBefore(val month: YearMonth, val runningSpend: List<Money>, val difference: Money) : LineReference

    data class FirstDayOfLedger(val date: LocalDate) : LineReference

    data object NothingToCompare : LineReference
}
