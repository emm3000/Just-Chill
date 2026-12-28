package com.emm.justchill.core.domain.limit

import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate

data class LeftToSpend(val limit: Money, private val monthByDay: MonthByDay) {

    val amount: Money = limit - monthByDay.spend

    val isOverLimit: Boolean = amount.cents < 0

    fun perDay(today: LocalDate): Money? {
        val daysLeft: Int = monthByDay.month.dates().count { date: LocalDate -> date >= today }
        return if (amount.cents <= 0 || daysLeft == 0) null else Money(amount.cents / daysLeft)
    }
}
