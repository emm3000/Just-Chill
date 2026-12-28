package com.emm.justchill.core.database.limit

import com.emm.justchill.core.database.Monthly_limitsQueries
import com.emm.justchill.core.database.shared.toYearMonthText
import com.emm.justchill.core.domain.limit.MonthlyLimit

internal fun Monthly_limitsQueries.save(limit: MonthlyLimit, now: Long) {
    val month: String = limit.month.toYearMonthText()
    insertOrIgnore(month = month, amount = limit.amount?.cents, createdAt = now, updatedAt = now)
    overwrite(amount = limit.amount?.cents, updatedAt = now, month = month)
}
