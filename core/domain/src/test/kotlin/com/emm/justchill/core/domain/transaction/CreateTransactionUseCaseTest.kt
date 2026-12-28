package com.emm.justchill.core.domain.transaction

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Instant

class CreateTransactionUseCaseTest {

    private val repository = mockk<TransactionRepository>()
    private val idProvider = mockk<UniqueIdProvider>()

    private val lima: TimeZone = TimeZoneContext.System.get("America/Lima")
    private val today = LocalDate(2026, Month.AUGUST, 11)
    private val clock = object : Clock {
        override fun now(): Instant =
            LocalDateTime(today, LocalTime(9, 0)).toInstant(lima, TransitionHandler.USE_OFFSET_BEFORE)
    }

    private val useCase = CreateTransactionUseCase(repository, idProvider, clock, lima)

    private val occurredAt = LocalDateTime(2026, Month.AUGUST, 10, 21, 47, 33)

    private val anyInsert = TransactionInsert(
        type = TransactionType.Income,
        amount = Money(10000L),
        description = "desc",
        categoryId = null,
        occurredAt = occurredAt,
        accountId = AccountId("acc-1"),
    )

    @Test
    fun `create stores occurredAt exactly as given`() = runTest {
        every { idProvider.id } returns "fixed-id"
        coEvery { repository.create(any(), any()) } just Runs

        useCase(anyInsert)

        coVerify(exactly = 1) {
            repository.create(TransactionId("fixed-id"), anyInsert)
        }
    }

    @Test
    fun `create does not touch the time of day it was handed`() = runTest {
        every { idProvider.id } returns "id"
        coEvery { repository.create(any(), any()) } just Runs

        useCase(anyInsert)

        coVerify { repository.create(any(), match { it.occurredAt == occurredAt }) }
    }

    @Test
    fun `create returns the id the movement was stored under`() = runTest {
        every { idProvider.id } returns "generated"
        coEvery { repository.create(any(), any()) } just Runs

        val savedId: TransactionId = useCase(anyInsert)

        assertEquals(TransactionId("generated"), savedId)
        coVerify(exactly = 1) { repository.create(savedId, any()) }
    }

    @Test
    fun `create should propagate DomainException from repository`() = runTest {
        every { idProvider.id } returns "id"
        coEvery { repository.create(any(), any()) } throws DomainException.DatabaseError(RuntimeException("boom"))

        val ex = assertFailsWith<DomainException.DatabaseError> { useCase(anyInsert) }
        assertEquals("boom", ex.message)
    }

    @Test
    fun `create should throw ValidationError when amount is zero`() = runTest {
        assertFailsWith<DomainException.ValidationError> {
            useCase(anyInsert.copy(amount = Money(0L)))
        }
        coVerify(exactly = 0) { repository.create(any(), any()) }
    }

    @Test
    fun `create should throw ValidationError when amount is negative`() = runTest {
        assertFailsWith<DomainException.ValidationError> {
            useCase(anyInsert.copy(amount = Money(-100L)))
        }
        coVerify(exactly = 0) { repository.create(any(), any()) }
    }

    @Test
    fun `create should reject a date in the future and persist nothing`() = runTest {
        every { idProvider.id } returns "id"

        val ex = assertFailsWith<DomainException.ValidationError> {
            useCase(anyInsert.copy(occurredAt = LocalDateTime(2026, Month.AUGUST, 12, 0, 0)))
        }

        assertEquals(ValidationCode.DateInTheFuture, ex.code)
        coVerify(exactly = 0) { repository.create(any(), any()) }
    }

    @Test
    fun `create accepts a movement stamped later today than the clock reads`() = runTest {
        every { idProvider.id } returns "id"
        coEvery { repository.create(any(), any()) } just Runs

        useCase(anyInsert.copy(occurredAt = LocalDateTime(today, LocalTime(23, 0))))

        coVerify(exactly = 1) { repository.create(any(), any()) }
    }
}
