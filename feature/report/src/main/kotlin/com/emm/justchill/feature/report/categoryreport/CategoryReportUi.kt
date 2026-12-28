package com.emm.justchill.feature.report.categoryreport

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.feature.report.MonthSpendUi
import com.emm.justchill.feature.report.MonthTiming
import com.emm.justchill.feature.report.timingFrom
import com.emm.justchill.feature.report.wholeDifferenceWithMonthBefore
import kotlinx.datetime.LocalDate

data class CategoryReportUi(
    val name: String,
    val iconId: String?,
    val colorId: String?,
    val month: YearMonth,
    val today: LocalDate,
    val spend: Money,
    val wholePercentOfMonth: Int?,
    val differenceWithMonthBefore: Money?,
    val lastMonths: List<MonthSpendUi>,
    val movements: List<CategoryMovementUi>,
) {

    val timing: MonthTiming
        get() = month.timingFrom(YearMonth.of(today))
}

internal fun CategoryReportUi.asOf(newToday: LocalDate): CategoryReportUi {
    val onNewDay: CategoryReportUi = copy(today = newToday)
    if (onNewDay.timing == timing) return onNewDay

    val isClosed: Boolean = onNewDay.timing == MonthTiming.Closed
    return onNewDay.copy(
        differenceWithMonthBefore = if (isClosed) lastMonths.wholeDifferenceWithMonthBefore(month) else null,
    )
}
