package com.emm.justchill.core.domain.limit

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

class SetMonthlyLimitUseCase(
    private val monthlyLimitRepository: MonthlyLimitRepository,
    private val clock: Clock,
    private val zone: TimeZone,
) {

    suspend operator fun invoke(amount: Money) {
        ensureLimitInRange(amount)
        val currentMonth: YearMonth = YearMonth.of(clock.now().toEpochMilliseconds(), zone)
        monthlyLimitRepository.replaceFromMonthOn(MonthlyLimit(currentMonth, amount))
    }
}
