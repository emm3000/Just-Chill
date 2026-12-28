package com.emm.justchill.feature.report.components

import com.emm.justchill.core.presentation.format.NumberFormatEs
import com.emm.justchill.core.presentation.format.monthAbbrevLabel
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.feature.report.MonthSpendUi
import com.emm.justchill.feature.report.unsignedFormatted

private const val CENTS_PER_SOL: Double = 100.0

internal data class MonthBar(val month: MonthSpendUi, val fraction: Float, val tone: BarTone) {

    val isShownMonth: Boolean
        get() = tone != BarTone.OtherMonth

    val label: String
        get() = "${month.month.monthAbbrevLabel()}\n${NumberFormatEs.integerRounded(month.spend.cents / CENTS_PER_SOL)}"

    val spokenText: String
        get() = "${month.month.monthLabel()}: gastaste ${month.spend.unsignedFormatted()}"
}
