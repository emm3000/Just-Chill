package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.MonthLedger
import kotlinx.datetime.LocalDate

internal fun buildHomePage(today: LocalDate, ledger: MonthLedger): HomePage = when (ledger) {
    MonthLedger.Empty -> HomePage.EmptyLedger(today)

    is MonthLedger.Noted -> HomePage.Answered(
        answer = buildMonthAnswer(today, ledger),
        days = ledger.monthAndMonthBefore.daysOf(YearMonth.of(today), today),
    )
}
