package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.report.CategoryAmount
import com.emm.justchill.core.domain.report.GetMonthlyAmountByCategoryUseCase
import com.emm.justchill.core.domain.report.GetMonthlyComparisonUseCase
import com.emm.justchill.core.domain.report.GetMonthlySectionStatsUseCase
import com.emm.justchill.core.domain.report.GetSavingsRateUseCase
import com.emm.justchill.core.domain.report.GetTopCategoriesOverMonthsUseCase
import com.emm.justchill.core.domain.report.MonthlyComparison
import com.emm.justchill.core.domain.report.MonthlySectionStats
import com.emm.justchill.core.domain.report.MonthlyTotal
import com.emm.justchill.core.domain.report.SavingsRate
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.feature.report.components.comparisonTone
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val FIXED_DATE = LocalDate(2026, Month.MAY, 15)

class ReportViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val getMonthlyAmountByCategory: GetMonthlyAmountByCategoryUseCase = mockk()
    private val getMonthlyComparison: GetMonthlyComparisonUseCase = mockk()
    private val getMonthlySectionStats: GetMonthlySectionStatsUseCase = mockk()
    private val getSavingsRate: GetSavingsRateUseCase = mockk()
    private val getTopCategories: GetTopCategoriesOverMonthsUseCase = mockk()

    private val currentMonth: YearMonth = YearMonth.of(FIXED_DATE)

    private fun buildViewModel(dates: MutableStateFlow<LocalDate> = MutableStateFlow(FIXED_DATE)): ReportViewModel =
        ReportViewModel(
            getMonthlyAmountByCategory = getMonthlyAmountByCategory,
            getMonthlyComparison = getMonthlyComparison,
            getMonthlySectionStats = getMonthlySectionStats,
            getSavingsRate = getSavingsRate,
            getTopCategories = getTopCategories,
            todayFlow = FakeTodayFlow(dates),
        ).apply { onIntent(ReportIntent.ScreenShown) }

    private fun emptySavingsRate(): SavingsRate = SavingsRate(
        currentRatePercent = 0,
        deltaPointsVsPrior = null,
        monthly = emptyList(),
        averageIncome = Money.Zero,
        averageExpense = Money.Zero,
        monthsWithData = 0,
    )

    private fun stubEmptyReport() {
        coEvery { getMonthlyAmountByCategory(any(), any()) } returns emptyList()
        coEvery { getMonthlyComparison(any(), any()) } returns null
        coEvery { getMonthlySectionStats(any(), any()) } returns MonthlySectionStats(0, Money.Zero)
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate()
        coEvery { getTopCategories(any(), any(), any(), any()) } returns emptyList()
    }

    @Test
    fun `initial state has current month and Spend type`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals(currentMonth, vm.state.value.month)
        assertEquals(TransactionType.Spend, vm.state.value.selectedType)
    }

    @Test
    fun `the month it opens on is YearMonth of the date TodayFlow reports`() = runTest(testDispatcher) {
        stubEmptyReport()
        val date = LocalDate(2026, Month.SEPTEMBER, 1)

        val vm: ReportViewModel = buildViewModel(MutableStateFlow(date))
        advanceUntilIdle()

        assertEquals(YearMonth.of(date), vm.state.value.month)
    }

    @Test
    fun `the trends window is asked for the month TodayFlow reports`() = runTest(testDispatcher) {
        stubEmptyReport()
        val date = LocalDate(2026, Month.SEPTEMBER, 1)
        val expectedMonth: YearMonth = YearMonth.of(date)

        buildViewModel(MutableStateFlow(date))
        advanceUntilIdle()

        coVerify { getSavingsRate(expectedMonth, any()) }
        coVerify { getTopCategories(any(), expectedMonth, any(), any()) }
    }

    @Test
    fun `coming back to the screen reads the shown month and the trends again`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        vm.onIntent(ReportIntent.SelectMonth(YearMonth(2026, Month.MARCH)))
        advanceUntilIdle()
        val savedMeanwhile = CategoryAmount(CategoryId("cat-1"), "Comida", "red", Money(4_500L))
        coEvery {
            getMonthlyAmountByCategory(YearMonth(2026, Month.MARCH), TransactionType.Spend)
        } returns listOf(savedMeanwhile)
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate().copy(currentRatePercent = 35)

        vm.onIntent(ReportIntent.ScreenShown)
        advanceUntilIdle()

        assertEquals(
            listOf("Comida"),
            vm.state.value.shares.map(CategoryShare::name),
            "the ViewModel outlives a tab change, so a movement saved from another tab was missing from the report",
        )
        assertEquals(35L, vm.state.value.trends.savingsRatePercent)
        assertEquals(YearMonth(2026, Month.MARCH), vm.state.value.month, "coming back must not move the month")
    }

    @Test
    fun `state says whether the shown month is the current one`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        assertTrue(vm.state.value.isCurrentMonth, "The month it opens on IS the current one")

        vm.onIntent(ReportIntent.PreviousMonth)
        advanceUntilIdle()
        assertFalse(vm.state.value.isCurrentMonth)

        vm.onIntent(ReportIntent.JumpToCurrent)
        advanceUntilIdle()
        assertTrue(vm.state.value.isCurrentMonth)

        vm.onIntent(ReportIntent.SelectMonth(YearMonth(2024, Month.MARCH)))
        advanceUntilIdle()
        assertFalse(vm.state.value.isCurrentMonth)

        vm.onIntent(ReportIntent.SelectMonth(currentMonth))
        advanceUntilIdle()
        assertTrue(vm.state.value.isCurrentMonth, "Picking the current month is not a special case")
    }

    @Test
    fun `a month rollover corrects isCurrentMonth with no month move`() = runTest(testDispatcher) {
        stubEmptyReport()
        val dates: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, Month.AUGUST, 31))

        val vm: ReportViewModel = buildViewModel(dates)
        advanceUntilIdle()
        assertTrue(vm.state.value.isCurrentMonth, "August IS the current month on 31 August")

        dates.value = LocalDate(2026, Month.SEPTEMBER, 1)
        advanceUntilIdle()

        assertFalse(vm.state.value.isCurrentMonth, "the rollover must correct isCurrentMonth with no interaction")
        assertEquals(YearMonth(2026, Month.AUGUST), vm.state.value.month, "the month must not move")

        vm.onIntent(ReportIntent.JumpToCurrent)
        advanceUntilIdle()
        assertEquals(
            YearMonth(2026, Month.SEPTEMBER),
            vm.state.value.month,
            "JumpToCurrent reads the rolled-over month",
        )
        assertTrue(vm.state.value.isCurrentMonth)

        dates.value = LocalDate(2026, Month.OCTOBER, 1)
        advanceUntilIdle()

        assertFalse(vm.state.value.isCurrentMonth)
        assertEquals(
            YearMonth(2026, Month.SEPTEMBER),
            vm.state.value.month,
            "a month reached by JumpToCurrent stays put too",
        )
    }

    @Test
    fun `a failed trends load still corrects isCurrentMonth on a month rollover`() = runTest(testDispatcher) {
        stubEmptyReport()
        val dates: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, Month.AUGUST, 31))
        val vm: ReportViewModel = buildViewModel(dates)
        advanceUntilIdle()
        coEvery { getSavingsRate(any(), any()) } throws DomainException.DatabaseReadError(RuntimeException("locked"))

        dates.value = LocalDate(2026, Month.SEPTEMBER, 1)
        advanceUntilIdle()

        assertFalse(vm.state.value.isCurrentMonth)
    }

    @Test
    fun `a trends reload that fails in the same month keeps the figures on screen`() = runTest(testDispatcher) {
        stubEmptyReport()
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate().copy(currentRatePercent = 35)
        val vm: ReportViewModel = buildViewModel()
        val effects: MutableList<ReportEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.effect.collect { effect -> effects += effect }
        }
        advanceUntilIdle()
        val beforeTheReload: TrendsUiData = vm.state.value.trends
        coEvery { getSavingsRate(any(), any()) } throws DomainException.DatabaseReadError(RuntimeException("locked"))

        vm.onIntent(ReportIntent.SelectTab(ReportTab.Trends))
        advanceUntilIdle()

        assertEquals(listOf<ReportEffect>(ReportEffect.ShowError("No pudimos leer tu data")), effects)
        assertEquals(35L, beforeTheReload.savingsRatePercent)
        assertEquals(beforeTheReload, vm.state.value.trends)
    }

    @Test
    fun `a trends reload that fails after a month rollover leaves no figure of the old window`() =
        runTest(testDispatcher) {
            stubEmptyReport()
            coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate().copy(currentRatePercent = 35)
            val dates: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, Month.AUGUST, 31))
            val vm: ReportViewModel = buildViewModel(dates)
            val effects: MutableList<ReportEffect> = mutableListOf()
            val shown: MutableList<TrendsUiData> = mutableListOf()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.effect.collect { effect -> effects += effect }
            }
            advanceUntilIdle()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.state.map { state -> state.trends }.distinctUntilChanged().collect { trends -> shown += trends }
            }
            coEvery {
                getSavingsRate(any(), any())
            } throws DomainException.DatabaseReadError(RuntimeException("locked"))

            dates.value = LocalDate(2026, Month.SEPTEMBER, 1)
            advanceUntilIdle()

            assertEquals(listOf<ReportEffect>(ReportEffect.ShowError("No pudimos leer tu data")), effects)
            assertEquals(listOf(35L, null), shown.map { trends -> trends.savingsRatePercent })
            assertEquals(TrendsUiData(), shown.last())
        }

    @Test
    fun `a month rollover moves the trends bar marker, not just the pill`() = runTest(testDispatcher) {
        val august = YearMonth(2026, Month.AUGUST)
        val september = YearMonth(2026, Month.SEPTEMBER)
        stubEmptyReport()
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate().copy(
            monthly = listOf(monthlyTotal(august), monthlyTotal(september)),
        )
        val dates: MutableStateFlow<LocalDate> = MutableStateFlow(LocalDate(2026, Month.AUGUST, 31))

        val vm: ReportViewModel = buildViewModel(dates)
        advanceUntilIdle()
        assertEquals(
            listOf(true, false),
            vm.state.value.trends.monthlyBars.map { it.isCurrentMonth },
            "on 31 August the August bar is the marked one",
        )

        dates.value = LocalDate(2026, Month.SEPTEMBER, 1)
        advanceUntilIdle()

        assertEquals(
            listOf(false, true),
            vm.state.value.trends.monthlyBars.map { it.isCurrentMonth },
            "the rollover must re-read the trends window with no interaction, or the chart keeps bolding August",
        )
    }

    private fun monthlyTotal(month: YearMonth, income: Money = Money.Zero, expense: Money = Money.Zero) =
        MonthlyTotal(yearMonth = month, income = income, expense = expense)

    @Test
    fun `PreviousMonth intent decrements month`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val original: YearMonth = vm.state.value.month
        vm.onIntent(ReportIntent.PreviousMonth)
        advanceUntilIdle()

        assertEquals(original.previous(), vm.state.value.month)
    }

    @Test
    fun `NextMonth intent increments month`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val original: YearMonth = vm.state.value.month
        vm.onIntent(ReportIntent.NextMonth)
        advanceUntilIdle()

        assertEquals(original.next(), vm.state.value.month)
    }

    @Test
    fun `JumpToCurrent resets month to current`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(ReportIntent.PreviousMonth)
        advanceUntilIdle()

        vm.onIntent(ReportIntent.JumpToCurrent)
        advanceUntilIdle()

        assertEquals(currentMonth, vm.state.value.month)
    }

    @Test
    fun `SelectMonth intent changes month to the selected value`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val target = YearMonth(2025, Month.MARCH)
        vm.onIntent(ReportIntent.SelectMonth(target))
        advanceUntilIdle()

        assertEquals(target, vm.state.value.month)
    }

    @Test
    fun `SelectType changes selectedType in state`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(ReportIntent.SelectType(TransactionType.Income))
        advanceUntilIdle()

        assertEquals(TransactionType.Income, vm.state.value.selectedType)
    }

    @Test
    fun `SelectTab changes selectedTab in state`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(ReportIntent.SelectTab(ReportTab.Trends))
        advanceUntilIdle()

        assertEquals(ReportTab.Trends, vm.state.value.selectedTab)
    }

    @Test
    fun `deltaText carries no arrow glyph, the pill draws its own icon`() = runTest(testDispatcher) {
        stubEmptyReport()
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate().copy(
            currentRatePercent = 20,
            deltaPointsVsPrior = -10,
        )
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val trends: TrendsUiData = vm.state.value.trends
        assertEquals("10 pts", trends.deltaText)
        assertEquals(false, trends.deltaIsPositive)
    }

    @Test
    fun `an extreme deficit after savings is a fall in the row, the sentence and the shared text`() =
        runTest(testDispatcher) {
            stubEmptyReport()
            coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate().copy(
                currentRatePercent = -2_999_999_900L,
                deltaPointsVsPrior = -2_999_999_935L,
            )
            val vm: ReportViewModel = buildViewModel()
            advanceUntilIdle()

            val state: ReportUiState = vm.state.value
            val sharedRate: String = ReportShareFormatter.buildTrendsShareText(state).lines()[1]
            assertEquals("−2999999900%", state.trends.savingsRateText)
            assertEquals("Bajó 2999999935 pts", state.trends.deltaDescription)
            assertEquals(
                "Gastaste el 3000000000% de lo que entró, 2999999935 puntos más que en los 6 meses previos.",
                state.trends.contextSentence,
            )
            assertEquals("Tasa de ahorro: −2999999900% (↓ 2999999935 pts vs. 6 meses previos)", sharedRate)
        }

    @Test
    fun `an improving delta reports the magnitude and a positive direction`() = runTest(testDispatcher) {
        stubEmptyReport()
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate().copy(
            currentRatePercent = 40,
            deltaPointsVsPrior = 7,
        )
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val trends: TrendsUiData = vm.state.value.trends
        assertEquals("7 pts", trends.deltaText)
        assertEquals(true, trends.deltaIsPositive)
    }

    @Test
    fun `an unchanged savings rate keeps the zero magnitude and reports no direction`() = runTest(testDispatcher) {
        stubEmptyReport()
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate().copy(
            currentRatePercent = 30,
            deltaPointsVsPrior = 0,
        )
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val trends: TrendsUiData = vm.state.value.trends
        assertEquals("0 pts", trends.deltaText)
        assertNull(trends.deltaIsPositive)
    }

    @Test
    fun `report with spend amounts updates totalFormatted and shares`() = runTest(testDispatcher) {
        val catId = CategoryId("cat-1")
        val spend = CategoryAmount(catId, "Comida", "red", Money(450_000L))

        coEvery { getMonthlyAmountByCategory(any(), TransactionType.Income) } returns emptyList()
        coEvery { getMonthlyAmountByCategory(any(), TransactionType.Spend) } returns listOf(spend)
        coEvery { getMonthlyComparison(any(), any()) } returns null
        coEvery { getMonthlySectionStats(any(), any()) } returns MonthlySectionStats(1, Money(450_000L))
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate()
        coEvery { getTopCategories(any(), any(), any(), any()) } returns emptyList()

        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val state: ReportUiState = vm.state.value
        assertTrue(state.totalFormatted.contains("4"), "Expected non-zero total, got: ${state.totalFormatted}")
        assertEquals(1, state.shares.size)
        assertEquals("Comida", state.shares.first().name)
        assertEquals(false, state.isEmpty)
        assertEquals(false, state.isMonthEmpty)
    }

    @Test
    fun `empty month sets isMonthEmpty to true`() = runTest(testDispatcher) {
        coEvery { getMonthlyAmountByCategory(any(), any()) } returns emptyList()
        coEvery { getMonthlyComparison(any(), any()) } returns null
        coEvery { getMonthlySectionStats(any(), any()) } returns MonthlySectionStats(0, Money.Zero)
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate()
        coEvery { getTopCategories(any(), any(), any(), any()) } returns emptyList()

        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        assertTrue(vm.state.value.isMonthEmpty)
    }

    private fun stubComparison(deltaPercent: Int, absoluteDelta: Money) {
        stubEmptyReport()
        coEvery { getMonthlyComparison(any(), any()) } returns MonthlyComparison(
            currentTotal = Money(100_00L),
            previousTotal = Money(80_00L),
            deltaPercent = deltaPercent,
            absoluteDelta = absoluteDelta,
        )
    }

    private fun TestScope.viewModelFor(
        type: TransactionType,
        deltaPercent: Int,
        absoluteDelta: Money = Money(if (deltaPercent < 0) -20_00L else 20_00L),
    ): ReportViewModel {
        stubComparison(deltaPercent, absoluteDelta)
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()
        vm.onIntent(ReportIntent.SelectType(type))
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `a spending rise stays monochrome, never danger`() = runTest(testDispatcher) {
        val vm: ReportViewModel = viewModelFor(TransactionType.Spend, deltaPercent = 25)

        assertEquals(true, vm.state.value.comparisonDirectionUp)
        assertEquals(false, vm.state.value.comparisonIsPositive)
        assertEquals(AmountTone.Neutral, comparisonTone(vm.state.value.comparisonIsPositive))
    }

    @Test
    fun `a spending drop is favourable`() = runTest(testDispatcher) {
        val vm: ReportViewModel = viewModelFor(TransactionType.Spend, deltaPercent = -25)

        assertEquals(false, vm.state.value.comparisonDirectionUp)
        assertEquals(true, vm.state.value.comparisonIsPositive)
        assertEquals(AmountTone.Pos, comparisonTone(vm.state.value.comparisonIsPositive))
    }

    @Test
    fun `an income drop stays monochrome, never danger`() = runTest(testDispatcher) {
        val vm: ReportViewModel = viewModelFor(TransactionType.Income, deltaPercent = -25)

        assertEquals(false, vm.state.value.comparisonDirectionUp)
        assertEquals(false, vm.state.value.comparisonIsPositive)
        assertEquals(AmountTone.Neutral, comparisonTone(vm.state.value.comparisonIsPositive))
    }

    @Test
    fun `an income rise is favourable`() = runTest(testDispatcher) {
        val vm: ReportViewModel = viewModelFor(TransactionType.Income, deltaPercent = 25)

        assertEquals(true, vm.state.value.comparisonDirectionUp)
        assertEquals(true, vm.state.value.comparisonIsPositive)
        assertEquals(AmountTone.Pos, comparisonTone(vm.state.value.comparisonIsPositive))
    }

    @Test
    fun `a spending drop reports the percent as a magnitude`() = runTest(testDispatcher) {
        val vm: ReportViewModel = viewModelFor(TransactionType.Spend, deltaPercent = -66)

        assertEquals(66, vm.state.value.comparisonPercent)
    }

    @Test
    fun `an income drop reports the percent as a magnitude`() = runTest(testDispatcher) {
        val vm: ReportViewModel = viewModelFor(TransactionType.Income, deltaPercent = -66)

        assertEquals(66, vm.state.value.comparisonPercent)
    }

    @Test
    fun `a rising spend pill reads its direction in words with the percent`() = runTest(testDispatcher) {
        val vm: ReportViewModel = viewModelFor(TransactionType.Spend, deltaPercent = 25)

        assertEquals("S/\u00A020 · 25%", vm.state.value.comparisonValueText)
        assertEquals("Subió S/\u00A020, 25%", vm.state.value.comparisonValueDescription)
    }

    @Test
    fun `a falling income pill reads its direction in words with the percent`() = runTest(testDispatcher) {
        val vm: ReportViewModel = viewModelFor(TransactionType.Income, deltaPercent = -66)

        assertEquals("S/\u00A020 · 66%", vm.state.value.comparisonValueText)
        assertEquals("Bajó S/\u00A020, 66%", vm.state.value.comparisonValueDescription)
    }

    @Test
    fun `a tiny-base percent caps in the pill text and its description`() = runTest(testDispatcher) {
        val vm: ReportViewModel = viewModelFor(TransactionType.Spend, deltaPercent = 44499)

        assertEquals("S/\u00A020 · más de 999%", vm.state.value.comparisonValueText)
        assertEquals("Subió S/\u00A020, más de 999%", vm.state.value.comparisonValueDescription)
    }

    @Test
    fun `a small fall that rounds to 0 percent reads Bajó`() = runTest(testDispatcher) {
        val vm: ReportViewModel = viewModelFor(TransactionType.Spend, deltaPercent = 0, absoluteDelta = Money(-5_00L))

        assertEquals(false, vm.state.value.comparisonDirectionUp)
        assertEquals(true, vm.state.value.comparisonIsPositive)
        assertEquals("Bajó ${CURRENCY_PREFIX}5, 0%", vm.state.value.comparisonValueDescription)
    }

    @Test
    fun `an unchanged month has no direction, no tint and reads Sin cambio`() = runTest(testDispatcher) {
        val vm: ReportViewModel = viewModelFor(TransactionType.Income, deltaPercent = 0, absoluteDelta = Money.Zero)

        assertEquals(null, vm.state.value.comparisonDirectionUp)
        assertEquals(null, vm.state.value.comparisonIsPositive)
        assertEquals(AmountTone.Neutral, comparisonTone(vm.state.value.comparisonIsPositive))
        assertEquals("${CURRENCY_PREFIX}0 · 0%", vm.state.value.comparisonValueText)
        assertEquals("Sin cambio, 0%", vm.state.value.comparisonValueDescription)
    }

    @Test
    fun `a month with no previous month has no pill text`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals(null, vm.state.value.comparisonValueText)
        assertEquals(null, vm.state.value.comparisonValueDescription)
    }

    @Test
    fun `a negative savings rate is a deficit and zero is not`() = runTest(testDispatcher) {
        stubEmptyReport()
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate().copy(currentRatePercent = -12)
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()
        assertTrue(vm.state.value.trends.isSavingsRateDeficit)

        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate().copy(currentRatePercent = 0)
        vm.onIntent(ReportIntent.SelectTab(ReportTab.Trends))
        advanceUntilIdle()
        assertFalse(vm.state.value.trends.isSavingsRateDeficit)
    }

    @Test
    fun `a period with nothing in has no rate on screen`() = runTest(testDispatcher) {
        stubEmptyReport()
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate().copy(currentRatePercent = null)

        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val trends: TrendsUiData = vm.state.value.trends
        assertEquals("Sin ingresos", trends.savingsRateText)
        assertEquals("No entró dinero en los últimos 6 meses.", trends.contextSentence)
        assertFalse(trends.isSavingsRateDeficit)
    }

    @Test
    fun `the trends bars scale against the tallest bar of the window`() = runTest(testDispatcher) {
        val august = YearMonth(2026, Month.AUGUST)
        val september = YearMonth(2026, Month.SEPTEMBER)
        stubEmptyReport()
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate().copy(
            monthly = listOf(
                monthlyTotal(august, income = Money(400_00L), expense = Money(100_00L)),
                monthlyTotal(september, income = Money(200_00L), expense = Money.Zero),
            ),
        )
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val bars: List<MonthlyBarItem> = vm.state.value.trends.monthlyBars
        assertEquals(listOf(1f, 0.5f), bars.map { it.incomeFraction })
        assertEquals(listOf(0.25f, 0f), bars.map { it.expenseFraction })
    }

    @Test
    fun `a window with no amounts scales every bar to zero`() = runTest(testDispatcher) {
        stubEmptyReport()
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate().copy(
            monthly = listOf(monthlyTotal(currentMonth)),
        )
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val bar: MonthlyBarItem = vm.state.value.trends.monthlyBars.single()
        assertEquals(0f, bar.incomeFraction)
        assertEquals(0f, bar.expenseFraction)
    }

    @Test
    fun `comparison data is set when previous month has transactions`() = runTest(testDispatcher) {
        coEvery { getMonthlyAmountByCategory(any(), any()) } returns emptyList()
        coEvery { getMonthlyComparison(any(), any()) } returns MonthlyComparison(
            currentTotal = Money(100_00L),
            previousTotal = Money(80_00L),
            deltaPercent = 25,
            absoluteDelta = Money(20_00L),
        )
        coEvery { getMonthlySectionStats(any(), any()) } returns MonthlySectionStats(0, Money.Zero)
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate()
        coEvery { getTopCategories(any(), any(), any(), any()) } returns emptyList()

        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val state: ReportUiState = vm.state.value
        assertEquals(25, state.comparisonPercent)
        assertTrue(state.comparisonAmountFormatted != null)
        assertTrue(state.comparisonText != null)
    }

    @Test
    fun `the sentence says the exact difference where the summary rounds it`() = runTest(testDispatcher) {
        stubEmptyReport()
        val spend: CategoryAmount = CategoryAmount(CategoryId("cat-1"), "Casa", "blue", Money(1_284_50L))
        coEvery { getMonthlyAmountByCategory(any(), TransactionType.Spend) } returns listOf(spend)
        coEvery { getMonthlyComparison(any(), any()) } returns MonthlyComparison(
            currentTotal = Money(1_284_50L),
            previousTotal = Money(1_490_20L),
            deltaPercent = -13,
            absoluteDelta = Money(-205_70L),
        )

        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val state: ReportUiState = vm.state.value
        assertEquals("Gastaste S/\u00A01,284.50, S/\u00A0205.70 menos que en abril.", state.sentence)
        assertEquals("S/\u00A0206", state.comparisonAmountFormatted)
    }

    @Test
    fun `ShareReport intent emits ShareReport effect with non-blank text`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val effects: MutableList<ReportEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        vm.onIntent(ReportIntent.ShareReport)
        advanceUntilIdle()

        val shareEffect: ReportEffect.ShareReport? = effects.filterIsInstance<ReportEffect.ShareReport>().firstOrNull()
        assertTrue(shareEffect != null, "Expected ShareReport effect but got: $effects")
        assertTrue(shareEffect.text.isNotBlank())

        job.cancel()
    }

    private fun amountsOf(cents: Long): List<CategoryAmount> =
        listOf(CategoryAmount(CategoryId("cat-1"), "Casa", "blue", Money(cents)))

    @Test
    fun `a first load says no figure until it settles`() = runTest(testDispatcher) {
        stubEmptyReport()
        val gate: CompletableDeferred<List<CategoryAmount>> = CompletableDeferred()
        coEvery { getMonthlyAmountByCategory(any(), TransactionType.Spend) } coAnswers { gate.await() }

        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()
        assertFalse(vm.state.value.isLoaded)

        gate.complete(amountsOf(1_284_50L))
        advanceUntilIdle()
        assertTrue(vm.state.value.isLoaded)
    }

    @Test
    fun `the month and its total change together when the load settles`() = runTest(testDispatcher) {
        stubEmptyReport()
        val april: YearMonth = currentMonth.previous()
        val gate: CompletableDeferred<List<CategoryAmount>> = CompletableDeferred()
        coEvery { getMonthlyAmountByCategory(currentMonth, TransactionType.Spend) } returns amountsOf(1_284_50L)
        coEvery { getMonthlyAmountByCategory(april, TransactionType.Spend) } coAnswers { gate.await() }
        val vm: ReportViewModel = buildViewModel()
        val sentences: MutableList<String> = mutableListOf()
        advanceUntilIdle()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { state -> state.sentence }.distinctUntilChanged().collect { sentences += it }
        }

        vm.onIntent(ReportIntent.PreviousMonth)
        advanceUntilIdle()
        assertEquals(currentMonth, vm.state.value.month)

        gate.complete(amountsOf(1_490_20L))
        advanceUntilIdle()

        assertEquals(april, vm.state.value.month)
        assertEquals(
            listOf("Gastaste S/\u00A01,284.50 en mayo.", "Gastaste S/\u00A01,490.20 en abril."),
            sentences,
        )
    }

    @Test
    fun `the type and its total change together when the load settles`() = runTest(testDispatcher) {
        stubEmptyReport()
        val gate: CompletableDeferred<MonthlyComparison?> = CompletableDeferred()
        coEvery { getMonthlyAmountByCategory(any(), TransactionType.Spend) } returns amountsOf(1_284_50L)
        coEvery { getMonthlyAmountByCategory(any(), TransactionType.Income) } returns amountsOf(3_200_00L)
        coEvery { getMonthlyComparison(any(), TransactionType.Income) } coAnswers { gate.await() }
        val vm: ReportViewModel = buildViewModel()
        val sentences: MutableList<String> = mutableListOf()
        advanceUntilIdle()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { state -> state.sentence }.distinctUntilChanged().collect { sentences += it }
        }

        vm.onIntent(ReportIntent.SelectType(TransactionType.Income))
        advanceUntilIdle()
        gate.complete(null)
        advanceUntilIdle()

        assertEquals(
            listOf("Gastaste S/\u00A01,284.50 en mayo.", "Recibiste S/\u00A03,200.00 en mayo."),
            sentences,
        )
    }

    @Test
    fun `a month that fails to load leaves the last one whole and the next step starts from it`() =
        runTest(testDispatcher) {
            stubEmptyReport()
            val april: YearMonth = currentMonth.previous()
            coEvery { getMonthlyAmountByCategory(currentMonth, TransactionType.Spend) } returns amountsOf(1_284_50L)
            coEvery {
                getMonthlyAmountByCategory(april, any())
            } throws DomainException.DatabaseReadError(RuntimeException("locked"))
            val vm: ReportViewModel = buildViewModel()
            advanceUntilIdle()

            vm.onIntent(ReportIntent.PreviousMonth)
            advanceUntilIdle()
            assertEquals(currentMonth, vm.state.value.month)
            assertEquals("Gastaste S/\u00A01,284.50 en mayo.", vm.state.value.sentence)

            vm.onIntent(ReportIntent.NextMonth)
            advanceUntilIdle()
            assertEquals(currentMonth.next(), vm.state.value.month)
        }

    @Test
    fun `two quick steps back land two months back`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(ReportIntent.PreviousMonth)
        vm.onIntent(ReportIntent.PreviousMonth)
        advanceUntilIdle()

        assertEquals(currentMonth.previous().previous(), vm.state.value.month)
    }

    @Test
    fun `an older month that finishes late does not replace the newer one`() = runTest(testDispatcher) {
        stubEmptyReport()
        val january: YearMonth = YearMonth(2024, Month.JANUARY)
        val february: YearMonth = YearMonth(2024, Month.FEBRUARY)
        val januaryGate: CompletableDeferred<List<CategoryAmount>> = CompletableDeferred()
        coEvery { getMonthlyAmountByCategory(january, TransactionType.Spend) } coAnswers { januaryGate.await() }
        coEvery { getMonthlyAmountByCategory(february, TransactionType.Spend) } returns amountsOf(1_490_20L)
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(ReportIntent.SelectMonth(january))
        advanceUntilIdle()
        vm.onIntent(ReportIntent.SelectMonth(february))
        advanceUntilIdle()
        januaryGate.complete(amountsOf(1_284_50L))
        advanceUntilIdle()

        assertEquals(february, vm.state.value.month)
        assertEquals("Gastaste S/\u00A01,490.20 en febrero.", vm.state.value.sentence)
    }

    @Test
    fun `a type picked while a month loads keeps that month`() = runTest(testDispatcher) {
        stubEmptyReport()
        val april: YearMonth = currentMonth.previous()
        val spendGate: CompletableDeferred<List<CategoryAmount>> = CompletableDeferred()
        coEvery { getMonthlyAmountByCategory(april, TransactionType.Spend) } coAnswers { spendGate.await() }
        coEvery { getMonthlyAmountByCategory(april, TransactionType.Income) } returns amountsOf(3_200_00L)
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        vm.onIntent(ReportIntent.PreviousMonth)
        advanceUntilIdle()
        vm.onIntent(ReportIntent.SelectType(TransactionType.Income))
        spendGate.complete(emptyList())
        advanceUntilIdle()

        assertEquals("Recibiste S/\u00A03,200.00 en abril.", vm.state.value.sentence)
    }

    @Test
    fun `use case is called again after cancellation of previous load`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()

        val invocationsBefore: MutableList<YearMonth> = mutableListOf()
        coEvery { getMonthlyAmountByCategory(any(), TransactionType.Income) } coAnswers {
            invocationsBefore.add(firstArg())
            emptyList()
        }
        coEvery { getMonthlyAmountByCategory(any(), TransactionType.Spend) } returns emptyList()

        val month1 = YearMonth(2024, Month.MARCH)
        val month2 = YearMonth(2024, Month.APRIL)
        vm.onIntent(ReportIntent.SelectMonth(month1))
        vm.onIntent(ReportIntent.SelectMonth(month2))
        advanceUntilIdle()

        assertTrue(
            invocationsBefore.any { it == month2 },
            "Expected month2 to be queried, got: $invocationsBefore",
        )
        assertEquals(month2, vm.state.value.month)
    }

    @Test
    fun `use case error emits ShowError effect`() = runTest(testDispatcher) {
        coEvery { getMonthlyAmountByCategory(any(), any()) } throws RuntimeException("db error")
        coEvery { getSavingsRate(any(), any()) } returns emptySavingsRate()
        coEvery { getTopCategories(any(), any(), any(), any()) } returns emptyList()

        val vm: ReportViewModel = buildViewModel()
        val effects: MutableList<ReportEffect> = mutableListOf()
        val job: Job = launch { vm.effect.collect { effects.add(it) } }

        advanceUntilIdle()

        assertTrue(
            effects.any { it is ReportEffect.ShowError },
            "Expected ShowError effect but got: $effects",
        )

        job.cancel()
    }

    @Test
    fun `OnMonthSheetRequested opens the month sheet and OnMonthSheetDismissed closes it`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        advanceUntilIdle()
        assertFalse(vm.state.value.showMonthSheet)

        vm.onIntent(ReportIntent.OnMonthSheetRequested)
        advanceUntilIdle()
        assertTrue(vm.state.value.showMonthSheet)

        vm.onIntent(ReportIntent.OnMonthSheetDismissed)
        advanceUntilIdle()
        assertFalse(vm.state.value.showMonthSheet)
    }

    @Test
    fun `a month pick leaves the month sheet open until the sheet dismisses itself`() = runTest(testDispatcher) {
        stubEmptyReport()
        val vm: ReportViewModel = buildViewModel()
        val states: MutableList<Boolean> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.state.map { it.showMonthSheet }.distinctUntilChanged().collect { states += it }
        }
        advanceUntilIdle()

        vm.onIntent(ReportIntent.OnMonthSheetRequested)
        vm.onIntent(ReportIntent.SelectMonth(YearMonth(2025, Month.MARCH)))
        advanceUntilIdle()

        assertEquals(listOf(false, true), states)

        vm.onIntent(ReportIntent.OnMonthSheetDismissed)
        advanceUntilIdle()

        assertEquals(listOf(false, true, false), states)
    }
}
