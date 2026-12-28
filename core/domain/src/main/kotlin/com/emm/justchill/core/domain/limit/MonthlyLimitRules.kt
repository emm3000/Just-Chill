package com.emm.justchill.core.domain.limit

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode

private const val CENTS_PER_SOL: Long = 100L
private const val MIN_LIMIT_CENTS: Long = CENTS_PER_SOL
private const val MAX_LIMIT_CENTS: Long = 9_999_999L * CENTS_PER_SOL

internal fun ensureLimitInRange(amount: Money) {
    val isInRange: Boolean = amount.cents in MIN_LIMIT_CENTS..MAX_LIMIT_CENTS
    val isWholeSoles: Boolean = amount.cents % CENTS_PER_SOL == 0L
    if (!isInRange || !isWholeSoles) {
        throw DomainException.ValidationError(
            "A monthly limit of ${amount.cents} cents is not a whole number of soles in the accepted range",
            ValidationCode.MonthlyLimitOutOfRange,
        )
    }
}
