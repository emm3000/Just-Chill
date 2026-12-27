package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionFilter

data class RowsSubject(val month: YearMonth?, val filter: TransactionFilter)
