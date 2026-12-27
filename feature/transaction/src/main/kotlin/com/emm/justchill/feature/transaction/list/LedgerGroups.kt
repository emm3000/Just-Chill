package com.emm.justchill.feature.transaction.list

sealed interface LedgerGroups {

    val view: LedgerView

    data class ByCategory(val categories: List<CategoryGroup>) : LedgerGroups {
        override val view: LedgerView
            get() = LedgerView.Categories
    }

    data class ByDay(val months: List<CalendarMonth>) : LedgerGroups {
        override val view: LedgerView
            get() = LedgerView.Days
    }
}
