package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.MonthLedger
import kotlinx.datetime.LocalDate

internal fun buildHomePage(today: LocalDate, month: YearMonth, ledger: MonthLedger, limit: LimitOfMonth): HomePage =
    when (ledger) {
        MonthLedger.Empty -> HomePage.EmptyLedger(today)

        is MonthLedger.Noted -> HomePage.Answered(
            answer = buildMonthAnswer(today, month, ledger, limit),
            days = ledger.monthAndMonthBefore.daysOf(month, today),
            firstMonth = YearMonth.of(ledger.firstDay),
            isLimitOffered = limit is LimitOfMonth.Answered && limit.canBeOffered && month == YearMonth.of(today),
        )
    }
