package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal fun observeLimitOf(
    month: YearMonth,
    limits: MonthlyLimitRepository,
    offer: LimitOffer,
): Flow<LimitOfMonth.Answered> = combine(
    limits.inForceIn(month),
    limits.hasEverBeenSet(),
    offer.isLimitOfferDeclined,
) { amount: Money?, hasEverBeenSet: Boolean, isDeclined: Boolean ->
    LimitOfMonth.Answered(month = month, amount = amount, canBeOffered = !hasEverBeenSet && !isDeclined)
}
