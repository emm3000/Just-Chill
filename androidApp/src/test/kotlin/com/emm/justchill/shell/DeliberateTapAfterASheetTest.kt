package com.emm.justchill.shell

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.database.LedgerDatabase
import kotlinx.coroutines.Dispatchers
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertTrue

private const val QUICK_MILLIS: Long = 50L
private const val TOUCH_TARGET_RADIUS: Float = 24f

@RunWith(RobolectricTestRunner::class)
class DeliberateTapAfterASheetTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module { single { LedgerDatabase(database = get(), io = Dispatchers.Unconfined) } },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val yesterday: SemanticsMatcher = hasText("Ayer") and hasClickAction() and hasAnyAncestor(isDialog())

    @Before
    fun openTheApp() {
        host.saveOneOfEach()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
    }

    @Test
    fun `any key away from the finger is typed as soon as the sheet closes`() {
        openThePad()
        val spots: Map<Int, Offset> = (1..9).associateWith { digit: Int -> composeRule.spotOn(key(digit)) }

        openTheDaySheet()
        val finger: Offset = composeRule.spotOn(yesterday)
        composeRule.onNode(yesterday).performClick()
        val awayFromTheFinger: Map<Int, Offset> = spots.filterValues { it !in touchTargetAround(finger) }

        assertTrue(awayFromTheFinger.isNotEmpty(), "every key is under $finger")
        awayFromTheFinger.forEach { [digit: Int, spot: Offset] ->
            openTheDaySheet()
            closeTheDaySheetThenTap(finger, spot)

            composeRule.onNode(hasContentDescription("Guardar S/\u00A0$digit.00 en Comida")).assertIsDisplayed()
            composeRule.onNode(hasContentDescription("Borrar")).performClick()
        }
    }

    @Test
    fun `the same digit pressed twice in the sheet of an amount is two digits`() {
        composeRule.openFromInicio("Menú")
        composeRule.tapOnceDrawn(hasText("S/\u00A018.00") and hasClickAction())
        composeRule.waitUntilDrawn(key(5))

        composeRule.tapTheSameSpot(key(5), taps = 2, gapMillis = QUICK_MILLIS)
        composeRule.onNode(hasText("Listo") and hasClickAction()).performClick()

        composeRule.onNode(hasText("S/\u00A01,855.00") and hasClickAction()).assertIsDisplayed()
    }

    private fun key(digit: Int): SemanticsMatcher = hasContentDescription("$digit") and hasClickAction()

    private fun openThePad() {
        composeRule.tapOnceDrawn(hasContentDescription("Anotar movimiento"))
        composeRule.waitUntilDrawn(hasContentDescription("Sin monto"))
    }

    private fun openTheDaySheet() {
        composeRule.onNode((hasText("Hoy") or hasText("Ayer")) and hasClickAction()).performClick()
        composeRule.waitUntilDrawn(yesterday)
    }

    private fun closeTheDaySheetThenTap(finger: Offset, spot: Offset) {
        composeRule.mainClock.autoAdvance = false
        composeRule.tapTheWindowOnTop(finger)
        composeRule.letTheHostWorkFor(QUICK_MILLIS)
        composeRule.tapTheWindowOnTop(spot)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }

    private fun touchTargetAround(finger: Offset): Rect = Rect(center = finger, radius = TOUCH_TARGET_RADIUS)
}
