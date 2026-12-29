package com.emm.justchill.shell

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.rules.ActivityScenarioRule
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test

private const val BEFORE_THE_SHEET_IS_UP_MILLIS: Long = 48L

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1600dp")
class SheetKeptUnderAPageTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val moreCategories: SemanticsMatcher = hasContentDescription("Más categorías")
    private val newCategory: SemanticsMatcher = hasContentDescription("Nueva categoría")
    private val noCategory: SemanticsMatcher = hasText("Guardar sin categoría")
    private var shortcut: ShortcutIntent = ShortcutIntent()
    private var shortcutTaps: Int by mutableIntStateOf(0)

    @Before
    fun openTheApp() {
        host.saveOneOfEach()
        composeRule.setContent {
            KoinIsolatedContext(host.app) { AppNavHost(shortcut = shortcut, shortcutRequestId = shortcutTaps) }
        }
    }

    @Test
    fun `the categories of the pad are there after a new one is given up`() {
        openThePad()
        composeRule.tapOnceDrawn(moreCategories)

        assertBackReturnsToTheSheet(newCategory, noCategory)
    }

    @Test
    fun `the categories are there after a double tap that opened them`() {
        openThePad()
        doubleTapBeforeTheSheetIsUp(moreCategories)

        assertBackReturnsToTheSheet(newCategory, noCategory)
    }

    @Test
    fun `the accounts of the pad are there after a new one is given up`() {
        openThePad()
        composeRule.tapOnceDrawn(hasContentDescription("Con qué: Yape"))

        assertBackReturnsToTheSheet(hasContentDescription("Agregar otra"), hasText("¿Con qué pagaste?"))
    }

    @Test
    fun `the categories of a movement are there after a new one is given up`() {
        composeRule.openFromInicio("Menú")
        composeRule.tapOnceDrawn(control("En qué"))

        assertBackReturnsToTheSheet(newCategory, hasContentDescription("Buscar o crear") or hasText("Buscar o crear"))
    }

    @Test
    fun `the accounts of a movement are there after a new one is given up`() {
        composeRule.openFromInicio("Menú")
        composeRule.tapOnceDrawn(control("Con qué"))

        assertBackReturnsToTheSheet(control("Agregar otra cuenta"), control("Agregar otra cuenta"))
    }

    @Test
    fun `the categories are there after a back gesture and a second page`() {
        openThePad()
        composeRule.tapOnceDrawn(moreCategories)
        composeRule.tapThroughTheWindow(newCategory)
        composeRule.waitUntilDrawn(hasText("ej. Comida"))

        composeRule.onNode(hasText("ej. Comida")).performTouchInput { click() }

        goBackWithTheGesture()
        composeRule.waitUntilStill(noCategory)

        composeRule.tapThroughTheWindow(newCategory)
        composeRule.waitUntilDrawn(hasText("ej. Comida"))
        goBack()
        composeRule.waitUntilStill(noCategory)
        composeRule.onNode(noCategory).assertIsDisplayed()
    }

    @Test
    fun `the name typed in the sheet of an account is there after a shortcut opens the pad`() {
        composeRule.openAjustes()
        composeRule.tapOnceDrawn(control("Con qué pagas"))
        composeRule.tapOnceDrawn(control("Yape"))
        composeRule.typeTheName("Yape de Ana")

        openFromTheLauncher(ACTION_ADD_TRANSACTION)
        composeRule.waitUntilDrawn(hasContentDescription("Sin monto"))
        goBack()

        composeRule.waitUntilStill(hasText("Yape de Ana") and hasSetTextAction())
    }

    @Test
    fun `the days of a pad kept in another tab are there when it comes back`() {
        openThePad()
        composeRule.tapOnceDrawn(control("Hoy"))
        composeRule.waitUntilStill(hasText("¿Cuándo fue?"))

        openFromTheLauncher(ACTION_OPEN_LOANS)
        composeRule.waitUntilStill(control("Ana"))
        composeRule.onNode(hasContentDescription("Anotar movimiento")).performClick()

        composeRule.waitUntilStill(hasText("¿Cuándo fue?"))
    }

    @Test
    fun `the days opened with a double tap are there when the pad kept in another tab comes back`() {
        openThePad()
        doubleTapBeforeTheSheetIsUp(control("Hoy"))
        composeRule.waitUntilStill(hasText("¿Cuándo fue?"))

        openFromTheLauncher(ACTION_OPEN_LOANS)
        composeRule.waitUntilStill(control("Ana"))
        composeRule.onNode(hasContentDescription("Anotar movimiento")).performClick()

        composeRule.waitUntilStill(hasText("¿Cuándo fue?"))
    }

    @Test
    fun `the name typed in a sheet opened with a double tap is there after a shortcut opens the pad`() {
        composeRule.openAjustes()
        composeRule.tapOnceDrawn(control("Con qué pagas"))
        doubleTapBeforeTheSheetIsUp(control("Yape"))
        composeRule.typeTheName("Yape de Ana")

        openFromTheLauncher(ACTION_ADD_TRANSACTION)
        composeRule.waitUntilDrawn(hasContentDescription("Sin monto"))
        goBack()

        composeRule.waitUntilStill(hasText("Yape de Ana") and hasSetTextAction())
    }

    private fun doubleTapBeforeTheSheetIsUp(opener: SemanticsMatcher) {
        composeRule.waitUntilStill(opener)
        val spot: Offset = composeRule.onNode(opener).fetchSemanticsNode().boundsInRoot.center
        composeRule.mainClock.autoAdvance = false
        composeRule.onAllNodes(isRoot()).onFirst().performTouchInput { click(spot) }
        composeRule.letTheHostWorkFor(BEFORE_THE_SHEET_IS_UP_MILLIS)
        composeRule.onAllNodes(isRoot()).onFirst().performTouchInput { click(spot) }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }

    private fun openThePad() {
        composeRule.tapOnceDrawn(hasContentDescription("Anotar movimiento"))
        composeRule.waitUntilStill(hasContentDescription("Sin monto"))
    }

    private fun assertBackReturnsToTheSheet(opener: SemanticsMatcher, inTheSheet: SemanticsMatcher) {
        composeRule.tapThroughTheWindow(opener)
        composeRule.waitUntilGone(inTheSheet, from = hasContentDescription("Volver"))

        goBack()

        composeRule.waitUntilStill(inTheSheet)
        composeRule.onNode(inTheSheet).assertIsDisplayed()
    }

    private fun openFromTheLauncher(action: String) {
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        shortcut = ShortcutIntent(action = action)
        shortcutTaps++
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()
    }

    private fun goBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun goBackWithTheGesture() {
        val back: OnBackPressedDispatcher = composeRule.activity.onBackPressedDispatcher
        composeRule.runOnUiThread { back.dispatchOnBackStarted(gestureAt(0f)) }
        composeRule.waitForIdle()
        composeRule.runOnUiThread { back.dispatchOnBackProgressed(gestureAt(0.5f)) }
        composeRule.waitForIdle()
        composeRule.runOnUiThread { back.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun gestureAt(progress: Float): BackEventCompat =
        BackEventCompat(touchX = 0f, touchY = 0f, progress = progress, swipeEdge = BackEventCompat.EDGE_LEFT)
}
