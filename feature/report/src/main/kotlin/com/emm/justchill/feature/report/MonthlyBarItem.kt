package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.transaction.TransactionType

data class MonthlyBarItem(
    val monthName: String,
    val monthShortLabel: String,
    val isCurrentMonth: Boolean,
    val incomeAmount: Long,
    val expenseAmount: Long,
    val incomeFormatted: String,
    val expenseFormatted: String,
    val incomeFraction: Float = 0f,
    val expenseFraction: Float = 0f,
) {

    private val spokenMonth: String
        get() = if (isCurrentMonth) "$monthName, mes actual" else monthName

    val spokenIncomeAndSpend: String
        get() = "$spokenMonth: entró $incomeFormatted, salió $expenseFormatted"

    fun amount(type: TransactionType): Long = when (type) {
        TransactionType.Income -> incomeAmount
        TransactionType.Spend -> expenseAmount
    }

    fun amountFormatted(type: TransactionType): String = when (type) {
        TransactionType.Income -> incomeFormatted
        TransactionType.Spend -> expenseFormatted
    }

    fun spokenAmount(type: TransactionType): String = when (type) {
        TransactionType.Income -> "$spokenMonth: recibiste $incomeFormatted"
        TransactionType.Spend -> "$spokenMonth: gastaste $expenseFormatted"
    }
}
