package com.emm.justchill.core.domain.limit

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZoneContext
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Instant

class SetMonthlyLimitUseCaseTest {

    private val repository = FakeMonthlyLimitRepository()

    private val lastEveningOfNovemberInLima: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-01T03:00:00Z")
    }

    private val setMonthlyLimit =
        SetMonthlyLimitUseCase(repository, lastEveningOfNovemberInLima, TimeZoneContext.System.get("America/Lima"))

    @Test
    fun `the limit starts in the owner's local month`() = runTest {
        setMonthlyLimit(Money(150_000L))

        assertEquals(listOf(MonthlyLimit(YearMonth(2026, Month.NOVEMBER), Money(150_000L))), repository.stored)
    }

    @Test
    fun `one sol is the lowest limit accepted`() = runTest {
        setMonthlyLimit(Money(100L))

        assertEquals(Money(100L), repository.stored.single().amount)
    }

    @Test
    fun `zero is refused, because removing is its own action`() = runTest {
        assertRefused(Money.Zero)
    }

    @Test
    fun `a negative limit is refused`() = runTest {
        assertRefused(Money(-100L))
    }

    @Test
    fun `9,999,999 soles is the highest limit accepted`() = runTest {
        setMonthlyLimit(Money(999_999_900L))

        assertEquals(Money(999_999_900L), repository.stored.single().amount)
    }

    @Test
    fun `ten million soles is refused`() = runTest {
        assertRefused(Money(1_000_000_000L))
    }

    @Test
    fun `a limit with cents is refused`() = runTest {
        assertRefused(Money(150_050L))
    }

    private suspend fun assertRefused(amount: Money) {
        val refusal: DomainException.ValidationError =
            assertFailsWith<DomainException.ValidationError> { setMonthlyLimit(amount) }

        assertEquals(ValidationCode.MonthlyLimitOutOfRange, refusal.code)
        assertEquals(emptyList(), repository.stored)
    }
}
