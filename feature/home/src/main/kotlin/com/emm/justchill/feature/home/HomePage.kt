package com.emm.justchill.feature.home

import kotlinx.datetime.LocalDate

sealed interface HomePage {

    val today: LocalDate

    data class EmptyLedger(override val today: LocalDate) : HomePage

    data class Answered(val answer: MonthAnswer, val days: List<MonthDayUi>) : HomePage {

        override val today: LocalDate
            get() = answer.today
    }
}
