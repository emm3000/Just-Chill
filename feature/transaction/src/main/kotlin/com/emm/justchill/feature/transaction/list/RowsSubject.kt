package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionFilter

data class RowsSubject(val month: YearMonth?, val filter: TransactionFilter) {

    companion object {
        fun of(month: YearMonth, filter: TransactionFilter): RowsSubject =
            RowsSubject(month = month.takeIf { filter.isEmpty }, filter = filter)
    }
}
