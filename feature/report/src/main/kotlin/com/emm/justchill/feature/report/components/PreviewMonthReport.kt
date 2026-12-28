package com.emm.justchill.feature.report.components

import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.feature.report.AccountSpendUi
import com.emm.justchill.feature.report.CategorySpendUi
import com.emm.justchill.feature.report.MonthReportUi
import com.emm.justchill.feature.report.MonthSpendUi
import com.emm.justchill.feature.report.MonthTiming
import kotlinx.datetime.Month

internal val previewMonthReport: MonthReportUi = MonthReportUi(
    month = YearMonth(2026, Month.DECEMBER),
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
            spend = Money(75_750L),
            wholePercent = 65,
        ),
        CategorySpendUi(
            categoryId = "home",
            name = "Casa",
            iconId = "home",
            colorId = "purple",
            spend = Money(40_000L),
            wholePercent = 35,
        ),
    ),
    accounts = listOf(
        AccountSpendUi("Yape", AccountType.Wallet, spend = Money(75_750L), spendCount = 17),
        AccountSpendUi("Efectivo", AccountType.Cash, spend = Money(40_000L), spendCount = 1),
    ),
    lastMonths = listOf(
        MonthSpendUi(YearMonth(2026, Month.OCTOBER), Money(148_000L)),
        MonthSpendUi(YearMonth(2026, Month.NOVEMBER), Money(159_000L)),
        MonthSpendUi(YearMonth(2026, Month.DECEMBER), Money(115_750L)),
    ),
    hasMovements = true,
)
