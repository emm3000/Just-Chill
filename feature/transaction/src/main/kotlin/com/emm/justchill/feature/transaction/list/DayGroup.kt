package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.titlecaseFirstChar
import com.emm.justchill.core.presentation.transaction.TransactionUi
import com.emm.justchill.core.presentation.transaction.toUi
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus

data class DayGroup(
    val date: LocalDate,
    val today: LocalDate,
    val transactions: List<TransactionUi>,
    val spendTotal: Money? = null,
) {

    val spendTotalCents: Long?
        get() = spendTotal?.cents

    val primaryLabel: String
        get() = when (date) {
            today -> "Hoy, $weekdayAndDay"
            today.minus(1, DateTimeUnit.DAY) -> "Ayer, $weekdayAndDay"
            else -> weekdayAndDay.titlecaseFirstChar()
        }

    val fullDateLabel: String
        get() = "$primaryLabel de ${SpanishDateFormat.fullMonth(date.month)} de ${date.year}"

    private val weekdayAndDay: String
        get() = "${SpanishDateFormat.fullWeekday(date.dayOfWeek.isoDayNumber)} ${date.day}"
}

internal fun List<TransactionWithCategory>.toDayGroups(today: LocalDate): List<DayGroup> =
    groupBy { transaction -> transaction.occurredAt.date }
        .map { (date, transactions) ->
            DayGroup(
                date = date,
                today = today,
                transactions = transactions.toUi(),
                spendTotal = transactions.spendTotal(),
            )
        }

private fun List<TransactionWithCategory>.spendTotal(): Money? {
    val spendTransactions: List<TransactionWithCategory> = filter { it.type == TransactionType.Spend }
    if (spendTransactions.isEmpty()) return null
    return Money(spendTransactions.sumOf { it.amount.cents })
}
