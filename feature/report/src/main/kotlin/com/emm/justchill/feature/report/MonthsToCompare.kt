package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.coroutines.flow.first

private const val LAST_MONTHS: Int = 6
private const val BEFORE_ANY_MOVEMENT: String = "0001-01-01"

internal fun monthsToCompare(shownMonth: YearMonth): List<YearMonth> = YearMonth.windowEndingAt(shownMonth, LAST_MONTHS)

internal suspend fun TransactionRepository.monthsSinceTheFirstMovement(
    window: List<YearMonth>,
    transactions: List<TransactionWithCategory>,
): List<YearMonth> {
    val sinceFirstInWindow: List<YearMonth> =
        window.dropWhile { month: YearMonth -> transactions.of(month).isEmpty() }
    if (sinceFirstInWindow.size == window.size) return window

    val hasOlderMovements: Boolean =
        allInRange(BEFORE_ANY_MOVEMENT, window.first().startInclusiveDay()).first().isNotEmpty()
    return if (hasOlderMovements) window else sinceFirstInWindow
}
