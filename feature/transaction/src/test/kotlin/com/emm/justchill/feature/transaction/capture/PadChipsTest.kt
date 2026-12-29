package com.emm.justchill.feature.transaction.capture

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.category.CategoryOrder
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.transaction.TransactionType
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w1000dp-h1000dp-mdpi")
class PadChipsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val window: PadWindow = PadWindow(composeRule)

    private val tenNames: Array<String> =
        arrayOf("Comida", "Bus", "Mercado", "Salidas", "Casa", "Salud", "Luz", "Ropa", "Libros", "Regalos")

    @Test
    fun `a chip says what it saves before it is pressed`() {
        window.show()

        composeRule.onNodeWithContentDescription("Guardar S/\u00A018.00 en Comida").performClick()

        val picked: AddTransactionIntent = window.intents.last()
        assertIs<AddTransactionIntent.OnCategoryPicked>(picked)
        assertEquals("Comida", picked.value.name)
    }

    @Test
    fun `without an amount a chip promises no save but can be pressed`() {
        window.state = padWith("Comida", typed = "")
        window.show()

        composeRule.onNode(hasContentDescription("Guardar", substring = true)).assertDoesNotExist()
        composeRule.onNode(hasText("Comida") and hasClickAction()).assertIsEnabled().performClick()

        assertIs<AddTransactionIntent.OnCategoryPicked>(window.intents.last())
    }

    @Test
    fun `a common phone holds nine chips next to more`() {
        window.width = 390.dp
        window.height = 772.dp
        window.state = padWith(*tenNames)
        window.show()

        assertEquals(tenNames.toList() - "Regalos", tenNames.filter(::isOnThePad))
        window.label("Más").assertIsDisplayed()
    }

    @Test
    fun `the smallest phone holds five chips next to more`() {
        window.state = padWith(*tenNames)
        window.show()

        assertEquals(tenNames.take(5), tenNames.filter(::isOnThePad))
        window.label("Más").assertIsDisplayed()
    }

    @Test
    fun `with no category the way to create one stays`() {
        window.state = padWith()
        window.show()

        composeRule.onNodeWithContentDescription("Más categorías").performClick()

        assertEquals<AddTransactionIntent>(
            AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Category),
            window.intents.last(),
        )
    }

    @Test
    fun `the amount that is missing is read aloud`() {
        window.state = padWith("Comida", typed = "").copy(attempt = SaveAttempt.Refused(MissingField.Amount))
        window.show()

        prompt("¿Cuánto fue?").assert(isLiveRegion)
    }

    @Test
    fun `the amount nobody tapped for is asked in silence`() {
        window.state = padWith("Comida", typed = "")
        window.show()

        prompt("¿Cuánto fue?").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
    }

    @Test
    fun `a failed save is read aloud`() {
        window.state = padWith("Comida").copy(attempt = SaveAttempt.Failed)
        window.show()

        prompt("No se guardó. Toca la categoría otra vez").assert(isLiveRegion)
    }

    @Test
    fun `a movement that was already noted is read aloud`() {
        window.state = padWith("Comida").copy(attempt = SaveAttempt.AlreadyNoted(canNoteAnother = true))
        window.show()

        prompt("Ya lo habías anotado. Toca para anotar otro").assert(isLiveRegion)
    }

    @Test
    fun `the same refusal is read again on the next tap`() {
        window.state = padWith("Comida", typed = "")
            .copy(attempt = SaveAttempt.Refused(MissingField.Amount), attemptCount = 1)
        window.show()
        prompt("¿Cuánto fue?").assertExists()

        window.state = window.state.copy(attemptCount = 2)
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(100)
        prompt("¿Cuánto fue?").assertDoesNotExist()

        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()
        prompt("¿Cuánto fue?").assertExists()
    }

    @Test
    fun `the chips change with the type`() {
        val spends: AddTransactionUiState = padWith("Comida")
        val salaries: CategoryOrder = CategoryOrder(listOf(salary), lastSavedFirst = emptyList())
        val loaded: PadCatalog.Loaded = assertIs<PadCatalog.Loaded>(spends.catalog)
        window.state = spends.copy(
            catalog = loaded.copy(categoryOrders = loaded.categoryOrders + (CategoryType.Income to salaries)),
        )
        window.show()
        window.label("Comida").assertIsDisplayed()

        window.state = window.state.copy(transactionType = TransactionType.Income)
        composeRule.waitForIdle()

        window.label("Sueldo").assertIsDisplayed()
        window.label("Comida").assertDoesNotExist()
    }

    @Test
    fun `an income is asked where it came from`() {
        window.state = padWith("Comida").copy(transactionType = TransactionType.Income)
        window.show()

        prompt("¿De dónde vino? Toca y queda guardado").assertExists()
    }

    @Test
    fun `no key takes a press while the movement is saved`() {
        window.state = padWith("Comida").copy(attempt = SaveAttempt.Running)
        window.show()

        composeRule.onNodeWithContentDescription("5").assertIsNotEnabled()
    }

    @Test
    fun `the other type is one tap away`() {
        window.show()

        composeRule.onNodeWithText("Ingreso").performClick()

        assertEquals<AddTransactionIntent>(
            AddTransactionIntent.OnTransactionTypeChange(TransactionType.Income),
            window.intents.last(),
        )
    }

    @Test
    fun `an unreadable catalog offers to read it again`() {
        window.state = padWith().copy(catalog = PadCatalog.Unread(isRetrying = false))
        window.show()

        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals<AddTransactionIntent>(AddTransactionIntent.OnRetryClicked, window.intents.last())
    }

    private val isLiveRegion: SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun prompt(text: String): SemanticsNodeInteraction = composeRule.onNodeWithContentDescription(text)

    private fun isOnThePad(name: String): Boolean =
        composeRule.onAllNodes(hasText(name)).fetchSemanticsNodes().isNotEmpty()
}
