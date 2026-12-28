package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class CreateUndoableLoanUseCaseTest {

    private val loans: CreatedLoans = CreatedLoans()
    private val generatedId: UniqueIdProvider = object : UniqueIdProvider {
        override val id: String = "loan-ana"
    }
    private val clock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-28T15:00:00Z")
    }
    private val createLoan: CreateUndoableLoanUseCase =
        CreateUndoableLoanUseCase(loans, generatedId, clock, TimeZone.UTC)

    @Test
    fun `the debt that is returned is the one that was stored`() = runTest {
        val insert: LoanInsert =
            LoanInsert("Ana", Money(10_000L), 1_000, "Entradas", LocalDateTime(2026, Month.DECEMBER, 20, 12, 0))

        val returned: Loan = createLoan(insert)

        assertEquals(LoanId("loan-ana"), returned.id)
        assertEquals(listOf(returned), loans.created)
    }

    private class CreatedLoans : LoanRepository {

        val created: MutableList<Loan> = mutableListOf()

        override fun balancesByPerson(): Flow<List<PersonBalance>> = emptyFlow()

        override fun loansWithBalance(personKey: String): Flow<List<LoanBalance>> = emptyFlow()

        override fun byId(loanId: LoanId): Flow<Loan?> = emptyFlow()

        override suspend fun create(loan: Loan) {
            created += loan
        }

        override suspend fun update(loan: Loan): Unit = Unit

        override suspend fun delete(loanId: LoanId): Unit = Unit
    }
}
