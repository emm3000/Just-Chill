package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import io.mockk.CapturingSlot
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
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

class CreateLoanUseCaseTest {

    private val loanRepository = mockk<LoanRepository>()
    private val loanId: LoanId = LoanId("loan-1")

    private val lima: TimeZone = TimeZoneContext.System.get("America/Lima")
    private val today = LocalDate(2026, Month.AUGUST, 11)
    private val clock = object : Clock {
        override fun now(): Instant =
            LocalDateTime(today, LocalTime(9, 0)).toInstant(lima, TransitionHandler.USE_OFFSET_BEFORE)
    }

    private val useCase = CreateLoanUseCase(loanRepository, clock, lima)

    private val lentAt = LocalDateTime(2026, Month.AUGUST, 10, 12, 0)

    private val anyInsert = LoanInsert(
        direction = LoanDirection.Lent,
        personName = "Juan Pérez",
        principal = Money(50_000L),
        interestBps = 1_000,
        note = "for the trip",
        lentAt = lentAt,
    )

    @Test
    fun `create should throw ValidationError when person name is blank`() = runTest {
        val ex = assertFailsWith<DomainException.ValidationError> {
            useCase(loanId, anyInsert.copy(personName = "   "))
        }

        assertEquals(ValidationCode.PersonRequired, ex.code)
        coVerify(exactly = 0) { loanRepository.create(any()) }
    }

    @Test
    fun `create should throw ValidationError when principal is zero`() = runTest {
        val ex = assertFailsWith<DomainException.ValidationError> {
            useCase(loanId, anyInsert.copy(principal = Money(0L)))
        }

        assertEquals(ValidationCode.AmountMustBePositive, ex.code)
        coVerify(exactly = 0) { loanRepository.create(any()) }
    }

    @Test
    fun `create should throw ValidationError when principal is negative`() = runTest {
        val ex = assertFailsWith<DomainException.ValidationError> {
            useCase(loanId, anyInsert.copy(principal = Money(-100L)))
        }

        assertEquals(ValidationCode.AmountMustBePositive, ex.code)
        coVerify(exactly = 0) { loanRepository.create(any()) }
    }

    @Test
    fun `create should throw ValidationError when interest is below the minimum`() = runTest {
        val ex = assertFailsWith<DomainException.ValidationError> {
            useCase(loanId, anyInsert.copy(interestBps = MIN_INTEREST_BPS - 1))
        }

        assertEquals(ValidationCode.InterestOutOfRange, ex.code)
        coVerify(exactly = 0) { loanRepository.create(any()) }
    }

    @Test
    fun `create should throw ValidationError when interest is above the maximum`() = runTest {
        val ex = assertFailsWith<DomainException.ValidationError> {
            useCase(loanId, anyInsert.copy(interestBps = MAX_INTEREST_BPS + 1))
        }

        assertEquals(ValidationCode.InterestOutOfRange, ex.code)
        coVerify(exactly = 0) { loanRepository.create(any()) }
    }

    @Test
    fun `create should reject a date in the future and persist nothing`() = runTest {
        val ex = assertFailsWith<DomainException.ValidationError> {
            useCase(loanId, anyInsert.copy(lentAt = LocalDateTime(2026, Month.AUGUST, 12, 0, 0)))
        }

        assertEquals(ValidationCode.DateInTheFuture, ex.code)
        coVerify(exactly = 0) { loanRepository.create(any()) }
    }

    @Test
    fun `create derives personKey and totalDue and trims the stored name`() = runTest {
        coEvery { loanRepository.create(any()) } just Runs

        useCase(loanId, anyInsert.copy(personName = "  Juan Pérez  "))

        coVerify {
            loanRepository.create(
                match {
                    it.id == loanId &&
                        it.personName == "Juan Pérez" &&
                        it.personKey == "juan perez" &&
                        it.totalDue == Money(55_000L)
                },
            )
        }
    }

    @Test
    fun `the debt that is returned is the one that was stored`() = runTest {
        val stored: CapturingSlot<Loan> = slot<Loan>()
        coEvery { loanRepository.create(capture(stored)) } just Runs

        val returned: Loan = useCase(loanId, anyInsert)

        assertEquals(loanId, returned.id)
        assertEquals(stored.captured, returned)
    }

    @Test
    fun `a debt keeps the direction it was noted with`() = runTest {
        coEvery { loanRepository.create(any()) } just Runs

        val directions: List<LoanDirection> = LoanDirection.entries.map { direction: LoanDirection ->
            useCase(loanId, anyInsert.copy(direction = direction)).direction
        }

        assertEquals(listOf(LoanDirection.Lent, LoanDirection.Borrowed), directions)
    }

    @Test
    fun `create should propagate DomainException from repository`() = runTest {
        coEvery { loanRepository.create(any()) } throws DomainException.DatabaseError(
            RuntimeException("boom"),
            isDefect = true,
        )

        val ex = assertFailsWith<DomainException.DatabaseError> { useCase(loanId, anyInsert) }
        assertEquals("boom", ex.message)
    }
}
