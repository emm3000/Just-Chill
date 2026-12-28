package com.emm.justchill.feature.report.categoryreport

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.feature.report.MonthSpendUi
import com.emm.justchill.feature.report.december
import com.emm.justchill.feature.report.decemberReport
import com.emm.justchill.feature.report.november
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

internal val decemberFood: CategoryReportUi = CategoryReportUi(
    name = "Comida",
    iconId = "food",
    colorId = "orange",
    month = december,
    today = LocalDate(2026, Month.DECEMBER, 27),
    spend = Money(37_560L),
    wholePercentOfMonth = 32,
    differenceWithMonthBefore = Money(3_760L),
    lastMonths = decemberReport.lastMonths
        .zip(listOf(41_000L, 35_000L, 39_800L, 32_200L, 36_100L, 37_560L)) { lastMonth: MonthSpendUi, cents: Long ->
            MonthSpendUi(lastMonth.month, Money(cents))
        },
    movements = listOf(
        CategoryMovementUi("lunch", "Almuerzo", LocalDate(2026, Month.DECEMBER, 27), "Yape", Money(1_800L)),
        CategoryMovementUi("menu", "", LocalDate(2026, Month.DECEMBER, 22), "Efectivo", Money(1_850L)),
    ),
)

internal val novemberFood: CategoryReportUi = decemberFood.copy(
    month = november,
    spend = Money(36_100L),
    differenceWithMonthBefore = Money(3_900L),
    lastMonths = decemberFood.lastMonths.dropLast(1),
    movements = listOf(
        CategoryMovementUi("pizza", "Pizza", LocalDate(2026, Month.NOVEMBER, 21), "Yape", Money(2_600L)),
    ),
)

internal val foodWithNothingInDecember: CategoryReportUi = decemberFood.copy(
    spend = Money.Zero,
    wholePercentOfMonth = null,
    differenceWithMonthBefore = Money(-33_800L),
    lastMonths = decemberFood.lastMonths.dropLast(1) + MonthSpendUi(december, Money.Zero),
    movements = emptyList(),
)
