package com.emm.justchill.shell

import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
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

private const val AFTER_THE_TAP_THAT_OPENED_THE_SHEET_MILLIS: Long = 600L

@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h914dp")
class SheetThatOpensAPageTappedTwiceTest(private val gapMillis: Long, animationScale: Float) {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule(
        ComposeUiTestConfig(
            effectContext = object : MotionDurationScale {
                override val scaleFactor: Float = animationScale
            },
        ),
    )

    private val searchField: SemanticsMatcher = hasSetTextAction() and hasContentDescription("Buscar o crear")
    private val wayBack: SemanticsMatcher = hasContentDescription("Volver")

    @Before
    fun openTheApp() {
        host.saveOneOfEach()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitUntilOnInicio(movementRow("Menú"))
    }

    @Test
    fun `the categories of the pad and the word are there on the way back`() {
        openThePad()
        composeRule.tapOnceDrawn(hasContentDescription("Más categorías"))

        assertTheWordIsThereOnTheWayBack()
    }

    @Test
    fun `the categories of a movement and the word are there on the way back`() {
        composeRule.openFromInicio("Menú")
        composeRule.tapOnceDrawn(control("En qué"))

        assertTheWordIsThereOnTheWayBack()
    }

    @Test
    fun `the categories of the pad are there after Nueva categoria is given up`() {
        openThePad()
        composeRule.tapOnceDrawn(hasContentDescription("Más categorías"))

        assertTheSheetIsThereOnTheWayBack(hasContentDescription("Nueva categoría"), sheet = searchField)
    }

    @Test
    fun `the accounts of the pad are there on the way back`() {
        openThePad()
        composeRule.tapOnceDrawn(hasContentDescription("Con qué: Yape"))

        assertTheSheetIsThereOnTheWayBack(
            opener = hasContentDescription("Agregar otra"),
            sheet = hasText("¿Con qué pagaste?"),
        )
    }

    @Test
    fun `the accounts of a movement are there on the way back`() {
        composeRule.openFromInicio("Menú")
        composeRule.tapOnceDrawn(control("Con qué"))

        assertTheSheetIsThereOnTheWayBack(
            opener = control("Agregar otra cuenta"),
            sheet = control("Agregar otra cuenta"),
        )
    }

    private fun openThePad() {
        composeRule.tapOnceDrawn(hasContentDescription("Anotar movimiento"))
        composeRule.waitUntilStill(hasContentDescription("Sin monto"))
    }

    private fun assertTheWordIsThereOnTheWayBack() {
        composeRule.waitUntilStill(searchField)
        composeRule.onNode(searchField).performTextReplacement("gato")

        assertTheSheetIsThereOnTheWayBack(control("Crear «Gato»"), sheet = searchField and hasText("gato"))
    }

    private fun assertTheSheetIsThereOnTheWayBack(opener: SemanticsMatcher, sheet: SemanticsMatcher) {
        composeRule.waitUntilStill(opener)
        composeRule.mainClock.advanceTimeBy(AFTER_THE_TAP_THAT_OPENED_THE_SHEET_MILLIS)
        composeRule.tapTheSameSpot(opener, taps = 2, gapMillis = gapMillis)
        composeRule.waitUntilGone(sheet, from = wayBack)
        composeRule.waitForIdle()

        composeRule.onNode(wayBack).performClick()

        composeRule.waitUntilStill(sheet)
        composeRule.onNode(sheet).assertIsDisplayed()
    }

    companion object {

        @JvmStatic
        @Parameters(name = "{0} ms, animations at {1}")
        fun gapsAndAnimations(): List<Array<Any>> =
            listOf(0L, 16L, 33L, 55L, 80L, 126L, 200L, 300L).map { gapMillis: Long -> arrayOf<Any>(gapMillis, 1f) } +
                listOf(16L, 65L).map { gapMillis: Long -> arrayOf<Any>(gapMillis, 0f) }
    }
}
