package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral

data class CalendarDay(val movements: DayGroup, val income: Money?) {

    val key: CalendarDayKey
        get() = CalendarDayKey(movements.date)

    val spend: Money?
        get() = movements.spendTotal

    fun spokenSummary(isMonthNamed: Boolean): String {
        val date: String = if (isMonthNamed) movements.fullDateLabel else movements.primaryLabel
        val count: Int = movements.transactions.size
        return listOfNotNull(
            date,
            spend?.let { "gastaste ${formatNeutral(it.format())}" },
            income?.let { "entró ${formatNeutral(it.format())}" },
            if (count == 1) "1 movimiento" else "$count movimientos",
        ).joinToString()
    }
}
