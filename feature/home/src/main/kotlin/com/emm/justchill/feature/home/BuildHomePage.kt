package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.datetime.LocalDate

internal fun buildHomePage(today: LocalDate, ledger: List<TransactionWithCategory>): HomePage {
    if (ledger.isEmpty()) return HomePage.EmptyLedger(today)

    return HomePage.Answered(
        answer = buildMonthAnswer(today, ledger),
        days = ledger.daysOf(YearMonth.of(today), today),
    )
}
