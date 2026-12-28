package com.emm.justchill.core.domain.transaction

import kotlinx.datetime.LocalDate

sealed interface MonthLedger {

    data object Empty : MonthLedger

    data class Noted(
        val firstDay: LocalDate,
        val lastDay: LocalDate,
        val monthAndMonthBefore: List<TransactionWithCategory>,
    ) : MonthLedger
}
