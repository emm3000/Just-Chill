package com.emm.justchill.core.backup

import com.emm.justchill.core.backup.shared.toYearMonthOrNull
import com.emm.justchill.core.backup.shared.toYearMonthText
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.serialization.Serializable

internal const val BACKUP_MONTHLY_LIMITS_SINCE_VERSION: Int = 5

@Serializable
data class MonthlyLimitDto(val month: String, val amountCents: Long?)

fun MonthlyLimit.toDto(): MonthlyLimitDto =
    MonthlyLimitDto(month = month.toYearMonthText(), amountCents = amount?.cents)

fun MonthlyLimitDto.toEntityOrNull(): MonthlyLimit? {
    val parsedMonth: YearMonth = month.toYearMonthOrNull() ?: return null
    return MonthlyLimit(month = parsedMonth, amount = amountCents?.let(::Money))
}
