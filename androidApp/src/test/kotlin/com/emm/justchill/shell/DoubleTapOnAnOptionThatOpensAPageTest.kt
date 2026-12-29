package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config

private const val LONGER_THAN_A_DOUBLE_TAP_MILLIS: Long = 600L

@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h914dp")
class DoubleTapOnAnOptionThatOpensAPageTest(private val gapMillis: Long) {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val emptyPad: SemanticsMatcher = hasContentDescription("Sin monto")
    private val editor: SemanticsMatcher = control("Cuándo")
    private val searchField: SemanticsMatcher = hasSetTextAction() and hasContentDescription("Buscar o crear")

    @Before
    fun openTheApp() {
        host.saveOneOfEach()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitUntilOnInicio(movementRow("Menú"))
    }

    @Test
    fun `Crear opens one page with the word, from the pad`() {
        openThePad()
        composeRule.tapOnceDrawn(hasContentDescription("Más categorías"))
        search("gato")

        assertOneBackReturnsTo(emptyPad, option = control("Crear «Gato»"), opened = nameField("Gato"))
    }

    @Test
    fun `Crear opens one page with the word, from a movement`() {
        composeRule.openFromInicio("Menú")
        composeRule.tapOnceDrawn(control("En qué"))
        search("gato")

        assertOneBackReturnsTo(editor, option = control("Crear «Gato»"), opened = nameField("Gato"))
    }

    @Test
    fun `Agregar otra opens one page, from the pad`() {
        openThePad()
        composeRule.tapOnceDrawn(hasContentDescription("Con qué: Yape"))

        assertOneBackReturnsTo(emptyPad, hasContentDescription("Agregar otra"), opened = hasText("Con qué pagas"))
    }

    @Test
    fun `Agregar otra cuenta opens one page, from a movement`() {
        composeRule.openFromInicio("Menú")
        composeRule.tapOnceDrawn(control("Con qué"))

        assertOneBackReturnsTo(editor, control("Agregar otra cuenta"), opened = hasText("Con qué pagas"))
    }

    private fun openThePad() {
        composeRule.tapOnceDrawn(hasContentDescription("Anotar movimiento"))
        composeRule.waitUntilStill(emptyPad)
    }

    private fun search(word: String) {
        composeRule.waitUntilStill(searchField)
        composeRule.onNode(searchField).performTextReplacement(word)
    }

    private fun nameField(name: String): SemanticsMatcher = hasSetTextAction() and hasText(name)

    private fun assertOneBackReturnsTo(page: SemanticsMatcher, option: SemanticsMatcher, opened: SemanticsMatcher) {
        composeRule.waitUntilStill(option)
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_DOUBLE_TAP_MILLIS)

        composeRule.tapTheSameSpot(option, taps = 2, gapMillis = gapMillis)
        composeRule.waitUntilStill(opened)
        composeRule.onNode(hasContentDescription("Volver")).performClick()

        composeRule.waitUntilStill(page)
        composeRule.onNode(page).assertIsDisplayed()
        composeRule.onNode(isDialog()).assertDoesNotExist()
    }

    companion object {

        @JvmStatic
        @Parameters(name = "{0} ms")
        fun gaps(): List<Long> = listOf(0L) + DOUBLE_TAP_GAPS_MILLIS
    }
}
