package com.emm.justchill.core.domain.limit

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZoneContext
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class RemoveMonthlyLimitUseCaseTest {

    private val october: YearMonth = YearMonth(2026, Month.OCTOBER)

    private val repository = FakeMonthlyLimitRepository()

    private val lastEveningOfNovemberInLima: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-01T03:00:00Z")
    }

    private val removeMonthlyLimit =
        RemoveMonthlyLimitUseCase(repository, lastEveningOfNovemberInLima, TimeZoneContext.System.get("America/Lima"))

    @Test
    fun `removing leaves no limit from the owner's local month on`() = runTest {
        repository.replaceFromMonthOn(MonthlyLimit(october, Money(150_000L)))

        removeMonthlyLimit()

        assertEquals(
            listOf(
                MonthlyLimit(october, Money(150_000L)),
                MonthlyLimit(YearMonth(2026, Month.NOVEMBER), amount = null),
            ),
            repository.stored,
        )
    }
}
