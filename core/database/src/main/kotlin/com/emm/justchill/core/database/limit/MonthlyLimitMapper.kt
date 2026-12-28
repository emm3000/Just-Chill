package com.emm.justchill.core.database.limit

import com.emm.justchill.core.database.Monthly_limits
import com.emm.justchill.core.database.shared.toYearMonthOrNull
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth

fun Monthly_limits.asExternalModelOrNull(): MonthlyLimit? {
    val parsedMonth: YearMonth = month.toYearMonthOrNull() ?: return null
    return MonthlyLimit(month = parsedMonth, amount = amount?.let(::Money))
}

fun List<Monthly_limits>.asExternalModel(): List<MonthlyLimit> = mapNotNull(Monthly_limits::asExternalModelOrNull)
