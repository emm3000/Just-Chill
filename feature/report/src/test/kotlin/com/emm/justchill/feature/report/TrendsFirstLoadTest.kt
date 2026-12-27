package com.emm.justchill.feature.report

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertIs

@RunWith(RobolectricTestRunner::class)
class TrendsFirstLoadTest {

    @get:Rule(order = 0)
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val stats: HeldStatsRepository = HeldStatsRepository(
        everyMonth = MonthCategoryAmounts(
            income = listOf(CategoryAmount(CategoryId("pay"), "Sueldo", "green", Money(1_000_00L))),
            expense = listOf(CategoryAmount(CategoryId("home"), "Casa", "blue", Money(740_00L))),
        ),
    )

    private val effects: MutableList<ReportEffect> = mutableListOf()

    private val figureMarks: List<String> = listOf("S/", "%", "pts", "Ahorraste", "Gastaste")

    @Test
    fun `Tendencias shows no figure while its first load runs`() {
        openTrends()

        assertNoFigure()
    }

    @Test
    fun `Tendencias shows its figures once the first load ends`() {
        openTrends()
        assertNoFigure()

        stats.finishTrends()

        composeRule.onNodeWithText("26%").assertIsDisplayed()
    }

    @Test
    fun `a first load that fails shows no figure`() {
        openTrends()

        stats.failTrends()
        composeRule.waitForIdle()

        assertIs<ReportEffect.ShowError>(effects.single())
        assertNoFigure()
    }

    @Test
    fun `Tendencias cannot be shared before its first load ends`() {
        openTrends()

        composeRule.onNodeWithContentDescription("Compartir reporte").assertIsNotEnabled()
    }

    @Test
    fun `Tendencias can be shared once its first load ends`() {
        openTrends()

        stats.finishTrends()

        composeRule.onNodeWithContentDescription("Compartir reporte").assertIsEnabled()
    }

    private fun assertNoFigure() {
        figureMarks.forEach { mark ->
            val figure: SemanticsMatcher =
                hasText(mark, substring = true) or hasContentDescription(mark, substring = true)
            composeRule.onAllNodes(figure).assertCountEquals(0)
        }
    }

    private fun openTrends() {
        val vm: ReportViewModel = ReportViewModel(
            getMonthlyAmountByCategory = GetMonthlyAmountByCategoryUseCase(stats),
            getMonthlyComparison = GetMonthlyComparisonUseCase(stats),
            getMonthlySectionStats = GetMonthlySectionStatsUseCase(stats),
            getSavingsRate = GetSavingsRateUseCase(stats),
            getTopCategories = GetTopCategoriesOverMonthsUseCase(stats),
            todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.DECEMBER, 27))),
        )
        composeRule.setContent {
            LaunchedEffect(vm) { vm.effect.collect { effect -> effects += effect } }
            EmmTheme { ReportScreen(vm = vm) }
        }
        vm.onIntent(ReportIntent.ScreenShown)
        composeRule.onNodeWithText("Tendencias").performClick()
    }
}
