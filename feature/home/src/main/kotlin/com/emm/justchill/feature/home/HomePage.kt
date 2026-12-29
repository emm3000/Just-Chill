package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.datetime.LocalDate

sealed interface HomePage {

    data object Loading : HomePage

    data object Unreadable : HomePage

    sealed interface Read : HomePage {

        val today: LocalDate

        val month: YearMonth
    }

    data class EmptyLedger(override val today: LocalDate) : Read {

        override val month: YearMonth
            get() = YearMonth.of(today)
    }

    data class Answered(
        val answer: MonthAnswer,
        val days: List<MonthDayUi>,
        val firstMonth: YearMonth,
        val isLimitOffered: Boolean,
    ) : Read {

        override val today: LocalDate
            get() = answer.today

        override val month: YearMonth
            get() = answer.month
    }
}
