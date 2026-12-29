package com.emm.justchill.feature.home.search

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.DpRect
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.home.ReadFailure
import com.emm.justchill.feature.home.december
import com.emm.justchill.feature.home.search.SearchIntent.SheetIntent
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import org.robolectric.util.ReflectionHelpers
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val BEFORE_IT_SETTLES_MS: Long = 1_400L
private const val KEYBOARD_DP: Int = 300
private const val ONE_TAXI: String = "1 movimiento, gastaste S/\u00A018.00"
private const val TWO_TAXIS: String = "2 movimientos, gastaste S/\u00A030.50"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class SearchScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val word: TransactionFilter = TransactionFilter(query = "taxi")
    private val oneTaxi: SearchUiState = searchState(word, taxi(december(22), 1_800L))
    private val twoTaxis: SearchUiState =
        searchState(word, taxi(december(22), 1_800L), taxi(december(20), 1_250L))
    private val intents: MutableList<SearchIntent> = mutableListOf()
    private val opened: MutableList<TransactionId> = mutableListOf()
    private var state: SearchUiState by mutableStateOf(SearchUiState())
    private var backs: Int = 0

    @Test
    fun `the field has the keyboard when the page opens`() {
        render(SearchUiState())

        field().assertIsFocused()
    }

    @Test
    fun `a chip takes the keyboard away before its sheet`() {
        render(SearchUiState())
        field().assertIsFocused()

        composeRule.onNodeWithContentDescription("Monto").performClick()

        field().assertIsNotFocused()
        assertEquals(listOf<SearchIntent>(SheetIntent.AmountsClicked), intents)
    }

    @Test
    fun `the categories are opened from their chip`() {
        render(SearchUiState())

        composeRule.onNodeWithContentDescription("Categoría").performClick()

        assertEquals(listOf<SearchIntent>(SheetIntent.CategoriesClicked), intents)
    }

    @Test
    fun `a chip that filters says by what`() {
        render(searchState(word.copy(categoryIds = setOf(CategoryId("car")))))

        composeRule.onNodeWithContentDescription("Categoría: Transporte").assertExists()
    }

    @Test
    fun `typing asks for the word`() {
        render(SearchUiState())

        field().performTextInput("taxi")
        composeRule.waitForIdle()

        assertEquals(listOf<SearchIntent>(SearchIntent.QueryChanged("taxi")), intents)
    }

    @Test
    fun `the arrow leaves the page`() {
        render(SearchUiState())

        composeRule.onNodeWithContentDescription("Volver").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun `a movement found opens`() {
        render(oneTaxi)

        composeRule.onNodeWithContentDescription("Gasto S/\u00A018.00").performClick()

        assertEquals(listOf(TransactionId("Taxi-2026-12-22-1800")), opened)
    }

    @Test
    fun `the count is told once it settles`() {
        render(oneTaxi)

        composeRule.mainClock.advanceTimeBy(BEFORE_IT_SETTLES_MS)
        composeRule.onNodeWithContentDescription(ONE_TAXI).assertDoesNotExist()
        settle()

        composeRule.onNodeWithContentDescription(ONE_TAXI)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `a count that changes while typing is not told`() {
        render(oneTaxi)
        settle()

        state = twoTaxis
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(BEFORE_IT_SETTLES_MS)

        composeRule.onNodeWithContentDescription(TWO_TAXIS).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(ONE_TAXI).assertExists()
    }

    @Test
    fun `a new count is told after the pause`() {
        render(oneTaxi)
        settle()

        state = twoTaxis
        settle()

        composeRule.onNodeWithContentDescription(TWO_TAXIS).assertExists()
    }

    @Test
    fun `the newest alone are told with the count`() {
        render(searchState(word, taxi(december(22), 1_800L), leftOut = december(21)))
        settle()

        composeRule.onNodeWithContentDescription("$ONE_TAXI. $NEWEST_ONLY").assertExists()
    }

    @Test
    fun `the total of a month says that it was spent`() {
        render(oneTaxi)

        composeRule.onNode(hasText("Diciembre, 1 movimiento"))
            .assert(hasContentDescription("gastaste S/\u00A018.00"))
    }

    @Test
    fun `nothing found is told once it settles`() {
        render(searchState(word))
        settle()

        composeRule.onNodeWithContentDescription("Nada con «taxi»")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `nothing found with a filter offers to quit it`() {
        render(searchState(word.copy(minAmount = Money(1_000L))))

        composeRule.onNodeWithText("Quitar el filtro").performScrollTo().performClick()

        assertEquals(listOf<SearchIntent>(SearchIntent.FiltersCleared), intents)
    }

    @Test
    fun `a failure offers to try again`() {
        render(SearchUiState(filter = word, lastFailure = FailedSearch(word, ReadFailure())))

        composeRule.onNodeWithText("Reintentar").performScrollTo().performClick()

        assertEquals(listOf<SearchIntent>(SearchIntent.RetryClicked), intents)
    }

    @Test
    fun `a failure over results offers to try again above them`() {
        render(oneTaxi.copy(lastFailure = FailedSearch(word, ReadFailure())))
        composeRule.onNodeWithText("Diciembre, 1 movimiento").assertExists()

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<SearchIntent>(SearchIntent.RetryClicked), intents)
    }

    @Test
    fun `a category is picked in its sheet`() {
        render(searchState(word).copy(openSheet = SearchSheet.Categories))

        category("Transporte").assertIsOff().performClick()

        assertEquals(listOf<SearchIntent>(SheetIntent.CategoryToggled(CategoryId("car"))), intents)
    }

    @Test
    fun `a category picked is checked in its sheet`() {
        render(
            searchState(word.copy(categoryIds = setOf(CategoryId("car")))).copy(openSheet = SearchSheet.Categories),
        )

        category("Transporte").assertIsOn()
        category("Comida").assertIsOff()
    }

    @Test
    fun `the sheet of categories opens without the keyboard`() {
        render(searchState(word).copy(openSheet = SearchSheet.Categories))

        sheetField().assertIsNotFocused()
    }

    @Test
    fun `the categories of the sheet are searched by name`() {
        render(searchState(word).copy(openSheet = SearchSheet.Categories))
        category("Comida").assertExists()

        sheetField().performTextInput("trans")

        category("Transporte").assertExists()
        category("Comida").assertDoesNotExist()
    }

    @Test
    fun `the field of the sheet says what it searches`() {
        render(searchState(word).copy(openSheet = SearchSheet.Categories))

        inSheet(hasSetTextAction() and hasContentDescription("Buscar una categoría")).assertExists()
    }

    @Test
    fun `a name that no category has is told`() {
        render(searchState(word).copy(openSheet = SearchSheet.Categories))

        sheetField().performTextInput("zzz")

        composeRule.onNodeWithText("Ninguna categoría se llama así.").assertExists()
    }

    @Test
    fun `quitting the categories takes the filter away`() {
        render(
            searchState(word.copy(categoryIds = setOf(CategoryId("car")))).copy(openSheet = SearchSheet.Categories),
        )

        inSheet(hasContentDescription("Quitar el filtro")).performClick()

        assertEquals(listOf<SearchIntent>(SheetIntent.CategoriesCleared), intents)
    }

    @Test
    fun `quitting the categories stays above the keyboard`() {
        render(
            searchState(word.copy(categoryIds = setOf(CategoryId("car")))).copy(openSheet = SearchSheet.Categories),
        )

        val keyboardTop: Float = openKeyboardOverTheSheet()

        val button: Rect = inSheet(hasContentDescription("Quitar el filtro")).fetchSemanticsNode().boundsInRoot
        assertTrue(button.height > 0f, "the button is not drawn")
        assertTrue(button.bottom <= keyboardTop, "the button ends at ${button.bottom}, the keyboard is at $keyboardTop")
    }

    @Test
    fun `a sheet without a filter has nothing to quit`() {
        render(searchState(word).copy(openSheet = SearchSheet.Categories))

        inSheet(hasText("Listo")).assertExists()
        inSheet(hasContentDescription("Quitar el filtro")).assertDoesNotExist()
    }

    @Test
    fun `the smallest amount is typed in its sheet`() {
        render(SearchUiState(openSheet = SearchSheet.Amounts(TypedAmountRange())))

        end("Desde").performTextInput("10")
        composeRule.waitForIdle()

        assertEquals(listOf<SearchIntent>(SheetIntent.SmallestAmountTyped("10")), intents)
    }

    @Test
    fun `the largest amount is typed in its sheet`() {
        render(SearchUiState(openSheet = SearchSheet.Amounts(TypedAmountRange())))

        end("Hasta").performTextInput("50")
        composeRule.waitForIdle()

        assertEquals(listOf<SearchIntent>(SheetIntent.LargestAmountTyped("50")), intents)
    }

    @Test
    fun `the sheet of amounts shows what was typed`() {
        render(SearchUiState(openSheet = SearchSheet.Amounts(TypedAmountRange().withSmallest("10,5"))))

        end("Desde").assertTextContains("S/\u00A010.5")
    }

    @Test
    fun `an end with nothing typed has no currency`() {
        render(SearchUiState(openSheet = SearchSheet.Amounts(TypedAmountRange().withSmallest("10"))))
        end("Desde").assertTextContains("S/\u00A010")

        end("Hasta").assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))
    }

    @Test
    fun `the smallest amount takes the keyboard only once its sheet is up`() {
        render(SearchUiState(openSheet = SearchSheet.Amounts(TypedAmountRange())))
        end("Desde").assertIsNotFocused()

        giveTheSheetTheFocusOfThePhone()

        end("Desde").assertIsFocused()
    }

    @Test
    fun `the two ends stand side by side`() {
        render(
            SearchUiState(openSheet = SearchSheet.Amounts(TypedAmountRange().withSmallest("10").withLargest("50"))),
        )

        val smallest: DpRect = end("Desde").getUnclippedBoundsInRoot()
        val largest: DpRect = end("Hasta").getUnclippedBoundsInRoot()
        assertEquals(smallest.top, largest.top)
        assertTrue(smallest.right < largest.left, "$smallest and $largest")
    }

    @Test
    fun `done closes the sheet of amounts`() {
        render(SearchUiState(openSheet = SearchSheet.Amounts(TypedAmountRange())))

        inSheet(hasText("Listo")).performClick()

        assertEquals(listOf<SearchIntent>(SheetIntent.AmountsClosed(smallest = "", largest = "")), intents)
    }

    @Test
    fun `quitting the range takes it away`() {
        render(SearchUiState(openSheet = SearchSheet.Amounts(TypedAmountRange().withLargest("50"))))

        inSheet(hasContentDescription("Quitar el filtro")).performClick()

        assertEquals(listOf<SearchIntent>(SheetIntent.AmountsCleared), intents)
    }

    private fun field(): SemanticsNodeInteraction =
        composeRule.onNode(hasSetTextAction() and hasContentDescription("Buscar"))

    private fun sheetField(): SemanticsNodeInteraction = inSheet(hasSetTextAction())

    private fun category(name: String): SemanticsNodeInteraction = inSheet(isToggleable() and hasText(name))

    private fun end(label: String): SemanticsNodeInteraction =
        inSheet(hasSetTextAction() and hasContentDescription(label))

    private fun inSheet(matcher: SemanticsMatcher): SemanticsNodeInteraction =
        composeRule.onNode(matcher and hasAnyAncestor(isDialog()))

    private fun openKeyboardOverTheSheet(): Float {
        val sheetWindow: View = checkNotNull(ShadowDialog.getLatestDialog().window).decorView
        val height: Int = (KEYBOARD_DP * composeRule.density.density).roundToInt()
        val keyboard: WindowInsetsCompat = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, height))
            .setVisible(WindowInsetsCompat.Type.ime(), true)
            .build()
        composeRule.runOnUiThread {
            val _: WindowInsetsCompat = ViewCompat.dispatchApplyWindowInsets(sheetWindow, keyboard)
        }
        composeRule.waitForIdle()
        return (sheetWindow.height - height).toFloat()
    }

    private fun giveTheSheetTheFocusOfThePhone() {
        val sheetWindow: View = checkNotNull(ShadowDialog.getLatestDialog().window).decorView
        composeRule.runOnUiThread {
            ReflectionHelpers.callInstanceMethod<Unit>(
                sheetWindow.viewTreeObserver,
                "dispatchOnWindowFocusChange",
                ReflectionHelpers.ClassParameter.from(Boolean::class.javaPrimitiveType, true),
            )
        }
        composeRule.waitForIdle()
    }

    private fun settle() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(2 * BEFORE_IT_SETTLES_MS)
        composeRule.waitForIdle()
    }

    private fun render(shown: SearchUiState) {
        state = shown
        composeRule.setContent {
            EmmTheme {
                SearchScreen(
                    state = state,
                    onIntent = { intents += it },
                    onBack = { backs++ },
                    onOpenTransaction = { opened += it },
                )
            }
        }
        composeRule.waitForIdle()
    }
}
