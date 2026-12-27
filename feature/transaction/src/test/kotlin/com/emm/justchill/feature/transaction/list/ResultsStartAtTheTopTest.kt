package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private val SHORT_WINDOW: Dp = 480.dp
private const val DAYS_WITH_MOVEMENTS: Int = 20
private val JULY: YearMonth = YearMonth(2026, Month.JULY)
private val AUGUST: YearMonth = YearMonth(2026, Month.AUGUST)
private val FOOD: Category = categoryFixture(id = "food", name = "Comida")

@RunWith(RobolectricTestRunner::class)
class ResultsStartAtTheTopTest {

    private val main: TestDispatcher = StandardTestDispatcher()

    @get:Rule(order = 0)
    val mainDispatcherRule = MainDispatcherRule(main)

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val ledger: MutableStateFlow<List<TransactionWithCategory>> =
        MutableStateFlow(movementsOf(AUGUST) + movementsOf(JULY))
    private val savedMonth: ResultSlot<YearMonth> = ResultSlot(mutableStateOf(null))
    private lateinit var viewModel: SeeTransactionsViewModel

    @Before
    fun openTheApp() {
        viewModel = SeeTransactionsViewModel(
            categoryRepository = FakeCategoryRepository(FOOD),
            transactionRepository = FakeTransactionRepository(ledger),
            todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.AUGUST, 31))),
            getCategoryGroups = GetCategoryGroups(grouping = main),
        )
        composeRule.setContent {
            EmmTheme {
                Box(Modifier.requiredHeight(SHORT_WINDOW)) {
                    SeeTransactionsScreen(
                        onEditTransaction = {},
                        vm = viewModel,
                        reselections = emptyFlow(),
                        savedMonth = savedMonth,
                    )
                }
            }
        }
        letResultsLand()
    }

    @Test
    fun `a search from an older month starts at its newest result`() {
        browseJulyScrolledDown()

        send(SeeTransactionsIntent.OnQueryChanged("movimiento"))
        letResultsLand()

        composeRule.onNode(movement("Agosto 20")).assertIsDisplayed()
    }

    @Test
    fun `a category picked from an older month starts at its newest result`() {
        browseJulyScrolledDown()

        send(SeeTransactionsIntent.OnCategorySelected(FOOD.categoryId.value))
        letResultsLand()

        composeRule.onNode(movement("Agosto 20")).assertIsDisplayed()
    }

    @Test
    fun `an amount range starts at its newest result`() {
        browseJulyScrolledDown()

        send(SeeTransactionsIntent.AmountFilterIntent.OnAmountSheetRequested(AmountRangeTarget.Min))
        send(SeeTransactionsIntent.AmountFilterIntent.OnAmountConfirmed("100"))
        letResultsLand()

        composeRule.onNode(movement("Agosto 20")).assertIsDisplayed()
    }

    @Test
    fun `a query widened by deleting a letter starts at its newest result`() {
        send(SeeTransactionsIntent.OnQueryChanged("Julio"))
        letResultsLand()

        send(SeeTransactionsIntent.OnQueryChanged("o"))
        letResultsLand()

        composeRule.onNode(movement("Agosto 20")).assertIsDisplayed()
    }

    @Test
    fun `opening the search shows the newest row of the month`() {
        browseJulyScrolledDown()

        send(SeeTransactionsIntent.ScreenChromeIntent.OnSearchRequested)
        letResultsLand()

        composeRule.onNode(movement("Julio 20")).assertIsDisplayed()
    }

    @Test
    fun `a movement saved with a filter on is in sight once its row arrives`() {
        send(SeeTransactionsIntent.OnQueryChanged("movimiento"))
        letResultsLand()
        scrollTo("Julio 5")

        savedMonth.post(AUGUST)
        letResultsLand()
        ledger.value = listOf(movementOf(AUGUST, day = 25)) + ledger.value
        letResultsLand()

        composeRule.onNode(movement("Agosto 25")).assertIsDisplayed()
    }

    @Test
    fun `rows that change under the same query keep the place`() {
        send(SeeTransactionsIntent.OnQueryChanged("movimiento"))
        letResultsLand()
        scrollTo("Julio 5")

        ledger.value = listOf(movementOf(AUGUST, day = 25)) + ledger.value
        letResultsLand()

        composeRule.onNode(movement("Julio 5")).assertIsDisplayed()
    }

    private fun browseJulyScrolledDown() {
        send(SeeTransactionsIntent.OnMonthSelected(JULY))
        letResultsLand()
        scrollTo("Julio 1")
    }

    private fun scrollTo(name: String) {
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(movement(name))
        composeRule.onNode(movement(name)).assertIsDisplayed()
        composeRule.onNode(movement("Agosto 20")).assertDoesNotExist()
    }

    private fun send(intent: SeeTransactionsIntent) {
        composeRule.runOnIdle { viewModel.onIntent(intent) }
        composeRule.waitForIdle()
    }

    private fun letResultsLand() {
        composeRule.waitForIdle()
        main.scheduler.advanceUntilIdle()
        composeRule.waitForIdle()
    }

    private fun movement(name: String): SemanticsMatcher =
        hasContentDescription("movimiento $name,", substring = true, ignoreCase = true)
}

private fun movementsOf(month: YearMonth): List<TransactionWithCategory> =
    (DAYS_WITH_MOVEMENTS downTo 1).map { day: Int -> movementOf(month, day) }

private fun movementOf(month: YearMonth, day: Int): TransactionWithCategory {
    val name: String = if (month == AUGUST) "Agosto" else "Julio"
    return transactionFixture(
        "$name $day",
        TransactionType.Spend,
        cents = 1_000L,
        month = month,
        daysIntoMonth = day,
        category = FOOD,
    )
}
