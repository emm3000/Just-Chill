package com.emm.justchill.feature.transaction.list

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.SEARCH_RESULT_LIMIT
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.SeeTransactionRoute
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val PHONE_WIDTH: Dp = 360.dp
private val PHONE_HEIGHT: Dp = 640.dp
private const val SMALLEST_GROWTH: Float = 1.24f
private const val SMALLEST_GAP: Float = 6f
private val AUGUST: YearMonth = YearMonth(2026, Month.AUGUST)
private val JULY: YearMonth = YearMonth(2026, Month.JULY)
private const val LAST_DAY: String = "Hoy, lunes 31, gastaste ${CURRENCY_PREFIX}270.06, 2 movimientos"
private const val PAYDAY: String = "Viernes 14, entró ${CURRENCY_PREFIX}999,000.00, 1 movimiento"
private const val LARGEST_SPEND: String = "Sábado 1, gastaste ${CURRENCY_PREFIX}9,900.00, 1 movimiento"
private const val JULY_DAY: String = "Domingo 5 de julio de 2026, gastaste ${CURRENCY_PREFIX}7.00, 1 movimiento"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DaysViewTest {

    private val main: TestDispatcher = StandardTestDispatcher()

    @get:Rule(order = 0)
    val mainDispatcherRule = MainDispatcherRule(main)

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val ledger: MutableStateFlow<List<TransactionWithCategory>> = MutableStateFlow(
        listOf(
            transactionFixture("cena", TransactionType.Spend, 20_000L, AUGUST, daysIntoMonth = 31),
            transactionFixture("taxi", TransactionType.Spend, 7_006L, AUGUST, daysIntoMonth = 31),
            transactionFixture("sueldo", TransactionType.Income, 99_900_000L, AUGUST, daysIntoMonth = 14),
            transactionFixture("alquiler", TransactionType.Spend, 990_000L, AUGUST, daysIntoMonth = 1),
            transactionFixture("feria", TransactionType.Spend, 88_800L, JULY, daysIntoMonth = 7),
            transactionFixture("ferretería", TransactionType.Spend, 88_800L, JULY, daysIntoMonth = 6),
            transactionFixture("pan", TransactionType.Spend, 700L, JULY),
        ),
    )
    private val reselections: MutableSharedFlow<BottomBarRoute> = MutableSharedFlow(extraBufferCapacity = 1)
    private val savedMonth: ResultSlot<YearMonth> = ResultSlot(mutableStateOf(null))
    private var fontScale: Float by mutableFloatStateOf(1f)
    private lateinit var viewModel: SeeTransactionsViewModel
    private lateinit var backDispatcher: OnBackPressedDispatcher

    @Before
    fun openTheDays() {
        viewModel = SeeTransactionsViewModel(
            categoryRepository = FakeCategoryRepository(),
            transactionRepository = FakeTransactionRepository(ledger),
            todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.AUGUST, 31))),
            getLedgerGroups = GetLedgerGroups(grouping = main),
        )
        composeRule.setContent {
            backDispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            val density: Density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                EmmTheme {
                    Box(Modifier.requiredSize(PHONE_WIDTH, PHONE_HEIGHT)) {
                        SeeTransactionsScreen(
                            onEditTransaction = {},
                            vm = viewModel,
                            reselections = reselections,
                            savedMonth = savedMonth,
                        )
                    }
                }
            }
        }
        letResultsLand()
        composeRule.onNodeWithText("Días").performClick()
        letResultsLand()
    }

    @Test
    fun `a tap on a day lands on its movements`() {
        open(LAST_DAY)

        composeRule.onNode(hasText("Hoy, lunes 31") and isHeading()).assertIsDisplayed()
        composeRule.onNode(movement("cena")).assertIsDisplayed()
        composeRule.onNode(movement("taxi")).assertIsDisplayed()
    }

    @Test
    fun `an opened day shows its exact spend`() {
        open(LAST_DAY)

        composeRule.onNodeWithText("${CURRENCY_PREFIX}270.06", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `an opened day without spend has no Gastado row`() {
        open(PAYDAY)

        composeRule.onNodeWithText("Entró", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onAllNodes(hasText("Gastado"), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `the system back returns to the same place of the days`() {
        list().performScrollToNode(hasContentDescription(LAST_DAY))
        val place: Float = scrolled()
        assertTrue(place > 0f, "the days did not scroll, so this proves nothing")
        open(LAST_DAY)

        systemBack()

        day(LAST_DAY).assertIsDisplayed()
        assertEquals(place, scrolled())
    }

    @Test
    fun `the back key returns to the days`() {
        open(LAST_DAY)

        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.waitForIdle()

        day(LAST_DAY).assertIsDisplayed()
    }

    @Test
    fun `back from a day opened in a search keeps the search`() {
        search("pan")
        open(JULY_DAY)

        systemBack()

        assertEquals("pan", viewModel.state.value.query)
        day(JULY_DAY).assertIsDisplayed()
    }

    @Test
    fun `a tap on the open tab closes the day at the top of the page`() {
        open(LAST_DAY)

        composeRule.runOnIdle { reselections.tryEmit(SeeTransactionRoute) }
        letResultsLand()

        composeRule.onNodeWithText("Días").assertIsDisplayed()
        assertEquals(0f, scrolled())
    }

    @Test
    fun `a movement saved from an opened day lands on the top of the days`() {
        open(LAST_DAY)

        savedMonth.post(AUGUST)
        letResultsLand()

        composeRule.onNodeWithText("Días").assertIsDisplayed()
        assertEquals(0f, scrolled())
    }

    @Test
    fun `only the days with movements are targets`() {
        list().performScrollToNode(hasContentDescription(LAST_DAY))

        composeRule.onNodeWithText("14", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onAllNodes(hasContentDescription(CURRENCY_PREFIX, substring = true)).assertCountEquals(3)
        composeRule.onAllNodes(hasText("15")).assertCountEquals(0)
    }

    @Test
    fun `today is the only underlined day`() {
        list().performScrollToNode(hasContentDescription(LAST_DAY))

        val underlined: List<String> = listOf("24", "25", "26", "27", "28", "29", "30", "31").filter { day: String ->
            composeRule.onNodeWithText(day, useUnmergedTree = true).isUnderlined()
        }

        assertEquals(listOf("31"), underlined)
    }

    @Test
    fun `every day with movements is announced as a button`() {
        everyDay { day: SemanticsNodeInteraction ->
            day.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        }
    }

    @Test
    fun `every day with movements is a 48dp target on a 360dp phone`() {
        everyDay { day: SemanticsNodeInteraction -> day.assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp) }
    }

    @Test
    @Config(qualifiers = "+xxhdpi")
    fun `every amount grows with the font up to 1,3`() {
        val widths: MutableMap<String, Float> = mutableMapOf()
        everyAmount { text: String, amount: SemanticsNodeInteraction -> widths[text] = amount.drawnWidth() }

        atFont(1.3f)

        everyAmount { text: String, amount: SemanticsNodeInteraction ->
            val growth: Float = amount.drawnWidth() / widths.getValue(text)
            assertTrue(growth >= SMALLEST_GROWTH, "$text grew only by $growth")
        }
    }

    @Test
    fun `every amount is whole at any font`() {
        listOf(1f, 1.3f, 2f).forEach { scale: Float ->
            atFont(scale)
            everyAmount { text: String, amount: SemanticsNodeInteraction ->
                assertFalse(amount.isTextCut(), "at $scale $text is cut")
            }
        }
    }

    @Test
    fun `the amounts of two days in a row never touch at any font`() {
        composeRule.runOnIdle { viewModel.onIntent(SeeTransactionsIntent.OnMonthSelected(JULY)) }
        letResultsLand()

        listOf(1f, 1.3f, 2f).forEach { scale: Float ->
            atFont(scale)
            list().performScrollToNode(hasContentDescription("Martes 7,", substring = true))
            val amounts: SemanticsNodeInteractionCollection =
                composeRule.onAllNodes(hasText("888"), useUnmergedTree = true)
            val gap: Float = amounts[1].drawnLeft() - amounts[0].drawnRight()
            assertTrue(gap >= SMALLEST_GAP, "at $scale the gap is $gap")
        }
    }

    @Test
    fun `each month of the results is a heading`() {
        search("a")

        listOf("Agosto 2026", "Julio 2026").forEach { month: String ->
            list().performScrollToNode(hasText(month))
            composeRule.onNode(hasText(month) and isHeading()).assertIsDisplayed()
        }
    }

    @Test
    fun `results cut at the search limit say so over the days`() {
        ledger.value = List(SEARCH_RESULT_LIMIT) { index: Int ->
            transactionFixture("pan $index", TransactionType.Spend, 100L, AUGUST)
        }
        search("pan")

        composeRule.onNodeWithText("Solo cuenta los $SEARCH_RESULT_LIMIT movimientos más recientes.")
            .assertIsDisplayed()
    }

    private fun everyDay(check: (SemanticsNodeInteraction) -> Unit) {
        listOf(LARGEST_SPEND, PAYDAY, LAST_DAY).forEach { spoken: String ->
            list().performScrollToNode(hasContentDescription(spoken))
            check(day(spoken))
        }
    }

    private fun everyAmount(check: (String, SemanticsNodeInteraction) -> Unit) {
        mapOf(LARGEST_SPEND to "9.9k", PAYDAY to "+999k", LAST_DAY to "270").forEach { (spoken: String, text: String) ->
            list().performScrollToNode(hasContentDescription(spoken))
            check(text, composeRule.onNodeWithText(text, useUnmergedTree = true))
        }
    }

    private fun atFont(scale: Float) {
        composeRule.runOnIdle { fontScale = scale }
        composeRule.waitForIdle()
    }

    private fun open(spoken: String) {
        list().performScrollToNode(hasContentDescription(spoken))
        day(spoken).performClick()
        composeRule.waitForIdle()
    }

    private fun search(query: String) {
        composeRule.runOnIdle { viewModel.onIntent(SeeTransactionsIntent.OnQueryChanged(query)) }
        letResultsLand()
    }

    private fun systemBack() {
        composeRule.runOnUiThread { backDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun letResultsLand() {
        composeRule.waitForIdle()
        main.scheduler.advanceUntilIdle()
        composeRule.waitForIdle()
    }

    private fun list(): SemanticsNodeInteraction = composeRule.onNode(hasScrollToNodeAction())

    private fun day(spoken: String): SemanticsNodeInteraction = composeRule.onNode(hasContentDescription(spoken))

    private fun movement(id: String): SemanticsMatcher = hasContentDescription("movimiento $id,", substring = true)

    private fun scrolled(): Float =
        list().fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
}
