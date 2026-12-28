package com.emm.justchill.core.database.shared

import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.datetime.LocalDate

private const val FIRST_DAY_SUFFIX: String = "-01"

internal fun YearMonth.toYearMonthText(): String = startInclusiveDay().removeSuffix(FIRST_DAY_SUFFIX)

internal fun String.toYearMonthOrNull(): YearMonth? = try {
    YearMonth.of(LocalDate.parse(this + FIRST_DAY_SUFFIX))
} catch (_: IllegalArgumentException) {
    null
}
