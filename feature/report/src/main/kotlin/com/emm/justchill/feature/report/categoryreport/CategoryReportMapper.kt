package com.emm.justchill.feature.report.categoryreport

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.feature.report.CategorySpendUi
import com.emm.justchill.feature.report.ComparedLedger
import com.emm.justchill.feature.report.MonthSpendUi
import com.emm.justchill.feature.report.UNCATEGORIZED
import com.emm.justchill.feature.report.categorySpends
import com.emm.justchill.feature.report.of
import com.emm.justchill.feature.report.spends

internal fun ComparedLedger.toCategoryReport(month: YearMonth, category: Category?): CategoryReportUi {
    val categorySpends: List<TransactionWithCategory> = transactions.spends()
        .filter { spend: TransactionWithCategory -> spend.category?.categoryId == category?.categoryId }
    val shareOfMonth: CategorySpendUi? = categorySpends(transactions.of(month).spends())
        .firstOrNull { share: CategorySpendUi -> share.categoryId == category?.categoryId?.value }

    return CategoryReportUi(
        name = category?.name ?: UNCATEGORIZED,
        iconId = category?.icon,
        colorId = category?.color,
        month = month,
        today = today,
        spend = MonthByDay(month, categorySpends).spend,
        wholePercentOfMonth = shareOfMonth?.wholePercent,
        differenceWithMonthBefore = spendDifferenceWithMonthBefore(month, categorySpends),
        lastMonths = notedMonths.map { noted: YearMonth ->
            MonthSpendUi(noted, MonthByDay(noted, categorySpends).spend)
        },
        movements = categorySpends.of(month).map(TransactionWithCategory::toMovementUi),
    )
}

private fun TransactionWithCategory.toMovementUi(): CategoryMovementUi = CategoryMovementUi(
    transactionId = transactionId.value,
    note = description,
    date = occurredAt.date,
    accountName = accountName,
    amount = amount,
)
