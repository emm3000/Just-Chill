package com.emm.justchill.feature.home

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val FAILED: String = "No pudimos leer tus movimientos"
private const val FIGURE: String = "S/\u00A01,157.50"
private const val SPOKEN_LINE: String = "Llevas S/"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.3f)
class HomeScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val answered: HomeUiState = HomeUiState(today = december(27), lastRead = comparedPage())
    private var state: HomeUiState by mutableStateOf(answered)
    private val intents: MutableList<HomeIntent> = mutableListOf()
    private val openedTransactions: MutableList<TransactionId> = mutableListOf()
    private lateinit var backPresses: OnBackPressedDispatcher
    private var settingsOpened: Int = 0
    private var copiesAsked: Int = 0
    private var limitPadsOpened: Int = 0

    @Test
    fun `a month that could not be read shows no figure`() {
        render()
        composeRule.onNodeWithText("Gastaste", substring = true).assertExists()
        composeRule.onNodeWithText(FIGURE).assertExists()

        state = answered.copy(lastRead = null, failure = ReadFailure())

        composeRule.onNodeWithText(FAILED).assertIsDisplayed()
        composeRule.onNodeWithText("Gastaste", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("S/", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a month that could not be read shows no line`() {
        render()
        line().assertExists()

        state = answered.copy(lastRead = null, failure = ReadFailure())

        composeRule.onNodeWithText(FAILED).assertIsDisplayed()
        line().assertDoesNotExist()
    }

    @Test
    fun `a month still being read shows no figure`() {
        render()
        composeRule.onNodeWithText("Gastaste", substring = true).assertExists()

        state = answered.copy(lastRead = null)

        composeRule.onNodeWithText("Gastaste", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText(FAILED).assertDoesNotExist()
    }

    @Test
    fun `a failure can be tried again`() {
        state = answered.copy(lastRead = null, failure = ReadFailure())
        render()

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.RetryClicked), intents)
    }

    @Test
    fun `a failure over a month on screen keeps its figure`() {
        state = answered.copy(failure = ReadFailure())
        render()

        composeRule.onNodeWithText(FIGURE, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a failure over a month on screen can be tried again`() {
        state = answered.copy(failure = ReadFailure())
        render()

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.RetryClicked), intents)
    }

    @Test
    fun `a failure already being tried again is not asked twice`() {
        state = answered.copy(lastRead = null, failure = ReadFailure(isRetrying = true))
        render()

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(emptyList(), intents)
    }

    @Test
    fun `a month already being read again is not asked twice`() {
        state = answered.copy(failure = ReadFailure(isRetrying = true))
        render()

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(emptyList(), intents)
    }

    @Test
    fun `a month before with no line is not named`() {
        state = answered.copy(lastRead = pageOn(december(27), spend(december(3), 5_000L)))
        render()

        composeRule.onNodeWithText("1 dic", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Noviembre", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `a first day with money that came in has the pair of amounts`() {
        state = answered.copy(lastRead = pageOfNewLedger(december(27), income(december(27), 320_000L)))
        render()

        composeRule.onNodeWithText("Entró", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `a month with nothing that came in has no pair of amounts`() {
        state = answered.copy(lastRead = pageWithNothingToCompare())
        render()

        composeRule.onNodeWithText("Gastaste", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Entró", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Diferencia", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `under the line of a month with a limit is what was spent beside what came in`() {
        state = answered.copy(lastRead = comparedPage(limit = Money(180_000L)))
        render()

        composeRule.onNode(textsAre(listOf("Gastaste", FIGURE))).assertExists()
        composeRule.onNode(textsAre(listOf("Entró", "+S/\u00A03,200.00"))).assertExists()
        composeRule.onNodeWithText("Diferencia").assertDoesNotExist()
    }

    @Test
    fun `under the line of a month with a limit is what was spent when nothing came in`() {
        state = answered.copy(lastRead = pageOn(december(27), limit = Money(180_000L)))
        render()

        composeRule.onNode(textsAre(listOf("Gastaste", "S/\u00A00.00"))).assertExists()
        composeRule.onNodeWithText("Entró").assertDoesNotExist()
    }

    @Test
    fun `under the line of a closed month with a limit is the difference`() {
        state = stateOf(closedNovember(limit = Money(180_000L)))
        render()

        composeRule.onNodeWithText("Entró").assertExists()
        composeRule.onNodeWithText("Diferencia").assertExists()
        composeRule.onNodeWithText("Gastaste").assertDoesNotExist()
    }

    @Test
    fun `the limit is named over its line where the month leaves it room`() {
        state = answered.copy(lastRead = comparedPage(limit = Money(180_000L)))
        render()

        assertTrue(boundsOf("Límite S/\u00A01,800").bottom < boundsOf("1 dic").top - 80.dp)
    }

    @Test
    fun `the limit is named on the axis where the line crosses its place`() {
        val page: HomePage = pageOn(december(27), spend(december(2), 188_640L), limit = Money(180_000L))
        state = answered.copy(lastRead = page)
        render()

        val name: DpRect = boundsOf("Límite S/\u00A01,800")
        assertTrue(name.top >= boundsOf("1 dic").top - 1.dp, "$name")
    }

    @Test
    fun `the words of the first movement keep clear of the limit on any day`() {
        val limits: List<Long> = listOf(100L, 1_000L, 1_200L, 1_300L, 1_600L, 2_000L, 2_500L, 3_200L, 180_000L)
        state = answered.copy(lastRead = firstDayWithLimit(day = 1, limitCents = 1_200L))
        render()

        for (day: Int in listOf(1, 15, 16, 31)) {
            for (limitCents: Long in limits) {
                val page: HomePage.Answered = firstDayWithLimit(day, limitCents)
                state = HomeUiState(today = page.today, lastRead = page)

                val words: DpRect = boundsOf("Tu línea empieza aquí")
                val name: DpRect = boundsOf(checkNotNull(page.answer.limit).nameOnTheLine())
                assertTrue(name.bottom <= words.top || name.top >= words.bottom, "$day, $limitCents: $words $name")
            }
        }
    }

    @Test
    fun `a limit that could not be read can be tried again`() {
        state = answered.copy(lastRead = comparedPage().withUnreadableLimit())
        render()

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.RetryClicked), intents)
    }

    @Test
    fun `one notice covers the movements with the limit when neither could be read`() {
        state = answered.copy(lastRead = comparedPage().withUnreadableLimit(), failure = ReadFailure())
        render()

        composeRule.onAllNodesWithText("Reintentar").assertCountEquals(1)
        composeRule.onNodeWithText("No pudimos volver a leer tus movimientos ni tu límite.").assertExists()
        composeRule.onNodeWithText("Reintentar").performClick()
        assertEquals(listOf<HomeIntent>(HomeIntent.RetryClicked), intents)
    }

    @Test
    fun `a limit that could not be read takes the place of what is left`() {
        state = answered.copy(lastRead = comparedPage(limit = Money(180_000L)))
        render()
        composeRule.onNodeWithText("Te quedan", substring = true).assertExists()

        state = answered.copy(lastRead = comparedPage().withUnreadableLimit())

        composeRule.onNodeWithText("No pudimos leer tu límite").assertExists()
        composeRule.onNodeWithText("Te quedan", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("hace un mes", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the offer opens the limit pad`() {
        state = answered.copy(lastRead = comparedPage().copy(isLimitOffered = true))
        render()

        composeRule.onNodeWithText("Poner un límite").performScrollTo().performClick()

        assertEquals(1, limitPadsOpened)
    }

    @Test
    fun `the offer can be declined`() {
        state = answered.copy(lastRead = comparedPage().copy(isLimitOffered = true))
        render()

        composeRule.onNodeWithText("Ahora no").performScrollTo().performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.LimitOfferDeclined), intents)
    }

    @Test
    fun `a page that offers nothing has no card`() {
        state = answered.copy(lastRead = comparedPage().copy(isLimitOffered = true))
        render()
        composeRule.onNodeWithText("Ahora no").assertExists()

        state = answered

        composeRule.onNodeWithText("Ahora no").assertDoesNotExist()
    }

    @Test
    fun `the gear opens Ajustes`() {
        render()

        composeRule.onNodeWithContentDescription("Ajustes").performClick()

        assertEquals(1, settingsOpened)
    }

    @Test
    fun `TalkBack gets the line as one sentence`() {
        render()

        composeRule.onNodeWithContentDescription(comparedAnswer().spokenLine()).assertExists()
        composeRule.onNodeWithText("Noviembre", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Noviembre").assertDoesNotExist()
    }

    @Test
    fun `TalkBack gets the answer as one stop`() {
        render()

        val answer: List<String> = listOf("Gastaste", FIGURE, "S/\u00A0142.50 menos que hace un mes")
        composeRule.onNode(textsAre(answer)).assertExists()
    }

    @Test
    fun `the first movement ever has no pair of amounts`() {
        render()
        composeRule.onNodeWithText("Entró", substring = true).assertExists()

        state = answered.copy(lastRead = firstMovementPage())

        composeRule.onNodeWithText("Entró", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Diferencia", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the month before is named between the two dates in every month`() {
        render()

        Month.entries.forEach { month: Month ->
            val lastDay: LocalDate = YearMonth(2026, month).dates().last()
            val monthBefore: YearMonth = YearMonth(2026, month).previous()
            val page: HomePage = pageOn(lastDay, spend(monthBefore.dates().first(), 1_000L))
            state = HomeUiState(today = lastDay, lastRead = page)

            val name: DpRect = boundsOf(monthBefore.monthLabel())
            assertTrue(boundsOf("1 ${SpanishDateFormat.shortMonth(month)}").right < name.left, "$month")
            assertTrue(name.right < boundsOf(SpanishDateFormat.dayShortMonth(lastDay)).left, "$month")
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-xxhdpi", fontScale = 1f)
    fun `the line is taller on a phone with room for it`() {
        render()

        assertEquals(168f, heightOverTheAxis().value, absoluteTolerance = 1f)
    }

    @Test
    fun `the line is shorter on the smallest phone`() {
        render()

        assertEquals(112f, heightOverTheAxis().value, absoluteTolerance = 1f)
    }

    @Test
    fun `the words of the first movement keep clear of their dot on any day`() {
        state = answered.copy(lastRead = firstMovementPage(december(1)))
        render()

        (1..31).forEach { day: Int ->
            state = answered.copy(lastRead = firstMovementPage(december(day)))

            val words: DpRect = boundsOf("Tu línea empieza aquí")
            val dotCenter: Dp = 340.dp * (day / 31f)
            val isClear: Boolean = words.right < dotCenter - 10.dp || words.left > dotCenter + 10.dp
            assertTrue(isClear && words.left >= 20.dp && words.right <= 340.dp, "day $day: $words")
        }
    }

    @Test
    fun `a day is a heading with its total`() {
        render()
        scrollTo(hasText("Hoy"))

        composeRule.onNode(isHeading() and hasText("Hoy") and hasText("S/\u00A030.50")).assertIsDisplayed()
    }

    @Test
    fun `a row is one stop that says all it holds`() {
        val lunch: TransactionWithCategory = spend(december(27), 1_800L).copy(description = "Almuerzo")
        state = answered.copy(lastRead = pageOn(december(27), lunch))
        render()
        scrollTo(hasText("Almuerzo"))

        composeRule.onNode(textsAre(listOf("Almuerzo", "Comida\u00A0· Efectivo", "S/\u00A018.00")))
            .assert(hasContentDescription("Gasto S/\u00A018.00"))
            .assert(hasClickAction())
    }

    @Test
    fun `a row opens its own movement`() {
        val lunch: TransactionWithCategory = spend(december(27), 1_800L).copy(description = "Almuerzo")
        val taxi: TransactionWithCategory = spend(december(27), 1_250L).copy(description = "Taxi")
        state = answered.copy(lastRead = pageOn(december(27), lunch, taxi))
        render()
        scrollTo(hasText("Taxi"))

        composeRule.onNodeWithText("Taxi").performClick()

        assertEquals(listOf(taxi.transactionId), openedTransactions)
    }

    @Test
    fun `an empty ledger shows no figure`() {
        render()
        composeRule.onNodeWithText("Gastaste", substring = true).assertExists()

        state = answered.copy(lastRead = HomePage.EmptyLedger(december(27)))

        composeRule.onNodeWithText("Todavía no anotas nada").assertExists()
        composeRule.onNodeWithText("Gastaste", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("S/", substring = true).assertDoesNotExist()
    }

    @Test
    fun `an empty month keeps its answer`() {
        state = answered.copy(lastRead = pageOn(december(27)))
        render()

        composeRule.onNodeWithText("Gastaste", substring = true).assertExists()
        scrollTo(hasText("Aún no hay nada en diciembre"))
        composeRule.onNodeWithText("Todavía no anotas nada").assertDoesNotExist()
    }

    @Test
    fun `a month with days does not pass for an empty one`() {
        state = answered.copy(lastRead = pageOn(december(27)))
        render()
        scrollTo(hasText("Aún no hay nada en diciembre"))

        state = answered.copy(lastRead = firstMovementPage())
        scrollTo(hasText("Hoy"))

        composeRule.onNodeWithText("Aún no hay nada en diciembre").assertDoesNotExist()
    }

    @Test
    fun `an empty ledger asks for a copy`() {
        state = answered.copy(lastRead = HomePage.EmptyLedger(december(27)))
        render()

        composeRule.onNodeWithText("Traer una copia").performScrollTo().performClick()

        assertEquals(1, copiesAsked)
    }

    @Test
    fun `an empty ledger that could not be read again can be tried again`() {
        state = answered.copy(lastRead = HomePage.EmptyLedger(december(27)), failure = ReadFailure())
        render()

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.RetryClicked), intents)
    }

    @Test
    fun `a failure that comes while the answer is on top is seen`() {
        render()

        state = answered.copy(failure = ReadFailure())

        composeRule.onNodeWithText("Puede que falte lo último").assertIsDisplayed()
    }

    @Test
    fun `a page of hundreds of movements composes only what it shows`() {
        val movements: List<TransactionWithCategory> = (1..500).map { cents: Int ->
            spend(december(27), cents.toLong())
        }
        state = answered.copy(lastRead = pageOn(december(27), *movements.toTypedArray()))
        render()
        scrollTo(hasText("Hoy"))

        val rows: Int =
            composeRule.onAllNodes(hasContentDescription("Gasto", substring = true)).fetchSemanticsNodes().size
        assertTrue(rows in 1..30, "$rows rows")
    }

    @Test
    fun `a movement saved above leaves the rows where they were`() {
        val movements: List<TransactionWithCategory> = (1..40).map { cents: Int -> spend(december(20), cents.toLong()) }
        state = answered.copy(lastRead = pageOn(december(27), *movements.toTypedArray()))
        render()
        val row: SemanticsMatcher = hasContentDescription("Gasto S/\u00A00.30")
        scrollTo(row)
        val top: Dp = composeRule.onNode(row).getUnclippedBoundsInRoot().top

        state = answered.copy(lastRead = pageOn(december(27), *movements.toTypedArray(), spend(december(27), 900L)))

        assertEquals(top, composeRule.onNode(row).getUnclippedBoundsInRoot().top)
    }

    @Test
    fun `the title opens the months`() {
        render()

        composeRule.onNodeWithText("Diciembre").performClick()

        assertEquals(listOf<HomeIntent>(HomeIntent.MonthTitleClicked), intents)
    }

    @Test
    fun `an empty ledger has no months to open`() {
        state = stateOf(HomePage.EmptyLedger(december(27)))
        render()

        composeRule.onNodeWithText("Diciembre").assert(!hasClickAction())
    }

    @Test
    fun `back from a closed month goes to the current one`() {
        state = stateOf(closedNovember())
        render()

        composeRule.runOnUiThread(backPresses::onBackPressed)

        assertEquals(listOf<HomeIntent>(HomeIntent.ClosedMonthLeft), intents)
    }

    @Test
    fun `back from the current month is left to the app`() {
        render()

        assertFalse(backPresses.hasEnabledCallbacks())
    }

    private fun firstDayWithLimit(day: Int, limitCents: Long): HomePage.Answered =
        pageOfNewLedger(december(day), spend(december(day), 1_200L), limit = Money(limitCents))

    private fun scrollTo(matcher: SemanticsMatcher) {
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(matcher)
    }

    private fun heightOverTheAxis(): Dp = boundsOf("1 dic").top - line().getUnclippedBoundsInRoot().top

    private fun textsAre(expected: List<String>): SemanticsMatcher = SemanticsMatcher("texts are $expected") { node ->
        node.config.getOrElseNullable(SemanticsProperties.Text) { null }?.map { it.text } == expected
    }

    private fun line(): SemanticsNodeInteraction = composeRule.onNodeWithContentDescription(
        SPOKEN_LINE,
        substring = true,
    )

    private fun boundsOf(text: String): DpRect =
        composeRule.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun render() {
        composeRule.setContent {
            backPresses = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            EmmTheme {
                HomeScreen(
                    state = state,
                    onIntent = { intents += it },
                    onOpenSearch = {},
                    onOpenSettings = { settingsOpened++ },
                    onOpenTransaction = { openedTransactions += it },
                    onOpenLimitPad = { limitPadsOpened++ },
                    isBringingCopy = false,
                    onBringCopy = { copiesAsked++ },
                )
            }
        }
        composeRule.waitForIdle()
    }
}
