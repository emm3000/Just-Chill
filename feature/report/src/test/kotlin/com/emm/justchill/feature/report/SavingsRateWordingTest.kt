package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.report.CategoryAmount
import com.emm.justchill.core.domain.report.GetMonthlyAmountByCategoryUseCase
import com.emm.justchill.core.domain.report.GetMonthlyComparisonUseCase
import com.emm.justchill.core.domain.report.GetMonthlySectionStatsUseCase
import com.emm.justchill.core.domain.report.GetSavingsRateUseCase
import com.emm.justchill.core.domain.report.GetTopCategoriesOverMonthsUseCase
import com.emm.justchill.core.domain.report.MonthCategoryAmounts
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

class SavingsRateWordingTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val wordingBySpentPerThousand: Map<Long, Pair<String, String>> = mapOf(
        995L to ("0%" to "Ahorraste el 0% de lo que entró, lo mismo que en los 6 meses previos."),
        1_000L to ("0%" to "Ahorraste el 0% de lo que entró, lo mismo que en los 6 meses previos."),
        1_004L to ("−1%" to "Gastaste el 101% de lo que entró, lo mismo que en los 6 meses previos."),
        1_005L to ("−1%" to "Gastaste el 101% de lo que entró, lo mismo que en los 6 meses previos."),
        1_120L to ("−12%" to "Gastaste el 112% de lo que entró, lo mismo que en los 6 meses previos."),
    )

    @Test
    fun `the row, the sentence and the shared text agree on the rate`() = runTest(testDispatcher) {
        wordingBySpentPerThousand.forEach { (spentPerThousand: Long, wording: Pair<String, String>) ->
            val (rate: String, sentence: String) = wording
            val vm: ReportViewModel = viewModelSpending(spentPerThousand)
            advanceUntilIdle()

            val state: ReportUiState = vm.state.value
            val sharedRate: String = ReportShareFormatter.buildTrendsShareText(state).lines()[1]
            assertEquals(rate, state.trends.savingsRateText)
            assertEquals(sentence, state.trends.contextSentence)
            assertEquals("Tasa de ahorro: $rate (0 pts vs. 6 meses previos)", sharedRate)
        }
    }

    private fun viewModelSpending(spentPerThousand: Long): ReportViewModel {
        val stats: HeldStatsRepository = HeldStatsRepository(
            everyMonth = MonthCategoryAmounts(
                income = listOf(CategoryAmount(CategoryId("pay"), "Sueldo", "green", Money(1_000_00L))),
                expense = listOf(CategoryAmount(CategoryId("home"), "Casa", "blue", Money(spentPerThousand * 100L))),
            ),
        )
        stats.finishTrends()
        return ReportViewModel(
            getMonthlyAmountByCategory = GetMonthlyAmountByCategoryUseCase(stats),
            getMonthlyComparison = GetMonthlyComparisonUseCase(stats),
            getMonthlySectionStats = GetMonthlySectionStatsUseCase(stats),
            getSavingsRate = GetSavingsRateUseCase(stats),
            getTopCategories = GetTopCategoriesOverMonthsUseCase(stats),
            todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.DECEMBER, 27))),
        ).apply { onIntent(ReportIntent.ScreenShown) }
    }
}
