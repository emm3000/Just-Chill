package com.emm.justchill.feature.report.categoryreport

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.feature.report.MonthSpendUi
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

internal val previewCategoryReport: CategoryReportUi = CategoryReportUi(
    name = "Comida",
    iconId = "food",
    colorId = "orange",
    month = YearMonth(2026, Month.DECEMBER),
    today = LocalDate(2026, Month.DECEMBER, 27),
    spend = Money(37_560L),
    wholePercentOfMonth = 32,
    differenceWithMonthBefore = Money(3_760L),
    lastMonths = listOf(
        MonthSpendUi(YearMonth(2026, Month.OCTOBER), Money(32_200L)),
        MonthSpendUi(YearMonth(2026, Month.NOVEMBER), Money(36_100L)),
        MonthSpendUi(YearMonth(2026, Month.DECEMBER), Money(37_560L)),
    ),
    movements = listOf(
        CategoryMovementUi("lunch", "Almuerzo", LocalDate(2026, Month.DECEMBER, 27), "Yape", Money(1_800L)),
        CategoryMovementUi("menu", "Menú", LocalDate(2026, Month.DECEMBER, 22), "Efectivo", Money(1_800L)),
    ),
)
