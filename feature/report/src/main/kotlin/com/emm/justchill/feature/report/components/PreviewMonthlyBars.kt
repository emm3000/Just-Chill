package com.emm.justchill.feature.report.components

import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import com.emm.justchill.feature.report.MonthlyBarItem

private const val SHORT_LABEL_LENGTH: Int = 3

internal val previewMonthlyBars: List<MonthlyBarItem> = listOf(
    previewMonth(name = "Julio", income = "2,900", expense = "1,350", incomeFraction = 0.9f, expenseFraction = 0.42f),
    previewMonth(name = "Agosto", income = "2,900", expense = "1,410", incomeFraction = 0.9f, expenseFraction = 0.44f),
    previewMonth(name = "Setiembre", income = "0", expense = "1,275", incomeFraction = 0f, expenseFraction = 0.4f),
    previewMonth(name = "Octubre", income = "3,200", expense = "1,520", incomeFraction = 1f, expenseFraction = 0.48f),
    previewMonth(name = "Noviembre", income = "3,200", expense = "1,490", incomeFraction = 1f, expenseFraction = 0.47f),
    previewMonth(name = "Diciembre", income = "3,200", expense = "1,285", incomeFraction = 1f, expenseFraction = 0.4f)
        .copy(isCurrentMonth = true),
)

private fun previewMonth(
    name: String,
    income: String,
    expense: String,
    incomeFraction: Float,
    expenseFraction: Float,
): MonthlyBarItem = MonthlyBarItem(
    monthName = name,
    monthShortLabel = name.take(SHORT_LABEL_LENGTH),
    isCurrentMonth = false,
    incomeAmount = income.filter(Char::isDigit).toLong(),
    expenseAmount = expense.filter(Char::isDigit).toLong(),
    incomeFormatted = "$CURRENCY_PREFIX$income",
    expenseFormatted = "$CURRENCY_PREFIX$expense",
    incomeFraction = incomeFraction,
    expenseFraction = expenseFraction,
)
