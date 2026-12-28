package com.emm.justchill.core.domain.report

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Month
import org.junit.Test
import kotlin.test.assertEquals

class GetMonthlySectionStatsUseCaseTest {

    private val repository: TransactionStatsRepository = mockk()
    private val useCase = GetMonthlySectionStatsUseCase(repository)

    private val month = YearMonth(2026, Month.MAY)

    @Test
    fun `answers the stats of the month's own day range`() = runTest {
        val mayStats = MonthlySectionStats(movementCount = 3, averageAmount = Money(33L))
        coEvery { repository.monthlyStats(TransactionType.Spend, "2026-05-01", "2026-06-01") } returns mayStats

        assertEquals(mayStats, useCase(month, TransactionType.Spend))
    }
}
