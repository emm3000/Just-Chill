package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.datetime.Month

internal val november: YearMonth = YearMonth(2026, Month.NOVEMBER)
internal val december: YearMonth = YearMonth(2026, Month.DECEMBER)

internal val decemberReport: MonthReportUi = MonthReportUi(
    month = december,
    timing = MonthTiming.Current,
    spend = Money(115_750L),
    income = Money(320_000L),
    differenceWithMonthBefore = Money(-14_250L),
    categories = listOf(
        CategorySpendUi(
            categoryId = "food",
            name = "Comida",
            iconId = "food",
            colorId = "orange",
            spend = Money(75_250L),
            wholePercent = 65,
        ),
        CategorySpendUi(
            categoryId = "car",
            name = "Transporte",
            iconId = "car",
            colorId = "blue",
            spend = Money(40_000L),
            wholePercent = 35,
        ),
        CategorySpendUi(
            categoryId = null,
            name = "Sin categoría",
            iconId = null,
            colorId = null,
            spend = Money(500L),
            wholePercent = 0,
        ),
    ),
    accounts = listOf(
        AccountSpendUi("Yape", AccountType.Wallet, spend = Money(75_750L), spendCount = 17),
        AccountSpendUi("Efectivo", AccountType.Cash, spend = Money(40_000L), spendCount = 1),
    ),
    lastMonths = YearMonth.windowEndingAt(december, 6)
        .zip(listOf(164_000L, 152_000L, 171_000L, 148_000L, 159_000L, 115_750L)) { month: YearMonth, cents: Long ->
            MonthSpendUi(month, Money(cents))
        },
    hasMovements = true,
)

internal val novemberReport: MonthReportUi = decemberReport.copy(
    month = november,
    timing = MonthTiming.Closed,
    spend = Money(159_000L),
    differenceWithMonthBefore = Money(11_000L),
    lastMonths = decemberReport.lastMonths.dropLast(1),
)

internal val emptyDecemberReport: MonthReportUi = decemberReport.copy(
    spend = Money.Zero,
    income = Money.Zero,
    differenceWithMonthBefore = Money(-14_250L),
    categories = emptyList(),
    accounts = emptyList(),
    lastMonths = decemberReport.lastMonths.dropLast(1) + MonthSpendUi(december, Money.Zero),
    hasMovements = false,
)

internal val limitedReport: MonthReportUi = decemberReport.copy(
    lastMonths = decemberReport.lastMonths.map { lastMonth: MonthSpendUi ->
        when {
            lastMonth.month < YearMonth(2026, Month.SEPTEMBER) -> lastMonth
            lastMonth.month < december -> lastMonth.copy(limit = Money(150_000L))
            else -> lastMonth.copy(limit = Money(180_000L))
        }
    },
)

internal val closedReportWithAChangedLimit: MonthReportUi = novemberReport.copy(
    lastMonths = novemberReport.lastMonths.map { lastMonth: MonthSpendUi ->
        lastMonth.copy(limit = Money(if (lastMonth.month < november) 150_000L else 180_000L))
    },
)
