package com.emm.justchill.core.domain.split

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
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

class SplitSpendUseCaseTest {

    private val repository: RecordingSpendSplitRepository = RecordingSpendSplitRepository()
    private val lima: TimeZone = TimeZoneContext.System.get("America/Lima")
    private val clock: Clock = object : Clock {
        override fun now(): Instant =
            LocalDateTime(2026, Month.DECEMBER, 27, 9, 0).toInstant(lima, TransitionHandler.USE_OFFSET_BEFORE)
    }
    private val ids: UniqueIdProvider = object : UniqueIdProvider {
        private var issued: Int = 0
        override val id: String get() = "loan-${++issued}"
    }
    private val splitSpend: SplitSpendUseCase = SplitSpendUseCase(repository, ids, clock, lima)

    @Test
    fun `each person gets one loan for their share`() = runTest {
        splitSpend(splitOf(8_000L, *peopleNamed(" Ana ", "Beto")))

        val expected: List<Loan> = listOf(
            loan(id = "loan-1", name = "Ana", key = "ana"),
            loan(id = "loan-2", name = "Beto", key = "beto"),
        )
        assertEquals(expected, repository.written.single().loans)
    }

    @Test
    fun `a split writes loans that were lent`() = runTest {
        splitSpend(splitOf(8_000L, *peopleNamed("Ana", "Beto")))

        val directions: List<LoanDirection> = repository.written.single().loans.map(Loan::direction)
        assertEquals(listOf(LoanDirection.Lent, LoanDirection.Lent), directions)
    }

    @Test
    fun `the spend is written with the reader's share`() = runTest {
        splitSpend(splitOf(8_000L, *peopleNamed("Ana", "Beto")))

        assertEquals(Money(2_668L), repository.written.single().ownShare)
    }

    @Test
    fun `a refused split writes nothing`() = runTest {
        val error: DomainException.ValidationError = assertFailsWith<DomainException.ValidationError> {
            splitSpend(splitOf(8_000L, SplitPerson("Ana", customShare = Money(9_000L))))
        }

        assertEquals(ValidationCode.SplitAboveSpend, error.code)
        assertEquals(emptyList(), repository.written)
    }

    @Test
    fun `a spend dated after today writes nothing`() = runTest {
        val tomorrow: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 28, 0, 0)
        val split: SpendSplit = splitOf(8_000L, *peopleNamed("Ana"))

        val error: DomainException.ValidationError = assertFailsWith<DomainException.ValidationError> {
            splitSpend(split.copy(spend = split.spend.copy(occurredAt = tomorrow)))
        }

        assertEquals(ValidationCode.DateInTheFuture, error.code)
        assertEquals(emptyList(), repository.written)
    }

    private fun loan(id: String, name: String, key: String): Loan = Loan(
        id = LoanId(id),
        personName = name,
        personKey = key,
        principal = Money(2_666L),
        interestBps = 0,
        totalDue = Money(2_666L),
        note = "Almuerzo",
        lentAt = lunchTime,
    )
}
