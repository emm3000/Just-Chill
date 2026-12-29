package com.emm.justchill

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.view.Window
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.test.core.app.ActivityScenario
import com.emm.justchill.core.preferences.ThemePreference
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.shell.openAjustes
import com.emm.justchill.shell.tab
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

private const val DARK_GROUND: String = "#FF0E0F12"
private const val LIGHT_GROUND: String = "#FFF3F4EE"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28, 35])
class MainActivityThemeTest {

    @get:Rule(order = 0)
    val graph = InstalledGraphRule()

    @get:Rule(order = 1)
    val composeRule: ComposeTestRule = createEmptyComposeRule()

    private val theme: ThemePreference
        get() = graph.host.get()

    @Test
    @Config(qualifiers = "+notnight")
    fun `before anything is drawn the window is the theme chosen on a light phone`() {
        assertWindowsBeforeTheFirstFrame(
            mapOf(
                ThemeChoice.Dark to DARK_GROUND,
                ThemeChoice.Light to LIGHT_GROUND,
                ThemeChoice.Phone to LIGHT_GROUND,
            ),
        )
    }

    @Test
    @Config(qualifiers = "+night")
    fun `before anything is drawn the window is the theme chosen on a dark phone`() {
        assertWindowsBeforeTheFirstFrame(
            mapOf(
                ThemeChoice.Dark to DARK_GROUND,
                ThemeChoice.Light to LIGHT_GROUND,
                ThemeChoice.Phone to DARK_GROUND,
            ),
        )
    }

    @Test
    @Config(qualifiers = "+notnight")
    fun `the app draws the theme chosen on a light phone`() {
        assertDrawn(ThemeChoice.Dark, DARK_GROUND)
        assertDrawn(ThemeChoice.Light, LIGHT_GROUND)
        assertDrawn(ThemeChoice.Phone, LIGHT_GROUND)
    }

    @Test
    @Config(qualifiers = "+night")
    fun `the app draws the theme chosen on a dark phone`() {
        assertDrawn(ThemeChoice.Dark, DARK_GROUND)
        assertDrawn(ThemeChoice.Light, LIGHT_GROUND)
        assertDrawn(ThemeChoice.Phone, DARK_GROUND)
    }

    @Test
    fun `picking Claro in Ajustes repaints the window, its bars and the page that is open`() {
        launch { scenario: ActivityScenario<MainActivity> ->
            composeRule.openAjustes()
            composeRule.onNode(hasText("Tema") and hasClickAction()).performScrollTo().performClick()
            composeRule.onNode(hasText("Claro") and hasClickAction() and hasAnyAncestor(isDialog())).performClick()
            composeRule.waitForIdle()

            assertEquals(LIGHT_GROUND, drawnGround())
            scenario.onActivity { activity: MainActivity -> activity.assertWindowIs(LIGHT_GROUND, "after the pick") }
            composeRule.onNode(hasText("Tema") and hasClickAction()).assertIsDisplayed()
        }
    }

    @Test
    fun `a change of theme keeps the screen that was open with what was typed`() {
        launch { scenario: ActivityScenario<MainActivity> ->
            typeOneAndTwo()
            val before: Activity = scenario.current()

            theme.choose(ThemeChoice.Light)
            composeRule.waitForIdle()

            assertEquals(LIGHT_GROUND, drawnGround())
            assertTypedIsThere()
            assertEquals(before, scenario.current())
        }
    }

    @Test
    @Config(qualifiers = "+notnight")
    fun `a phone that turns dark changes nothing while Claro is chosen`() {
        theme.choose(ThemeChoice.Light)
        launch { scenario: ActivityScenario<MainActivity> ->
            typeOneAndTwo()

            turnThePhoneDark(scenario)

            assertEquals(LIGHT_GROUND, drawnGround())
            scenario.onActivity { activity: MainActivity -> activity.assertWindowIs(LIGHT_GROUND, "dark phone") }
            assertTypedIsThere()
        }
    }

    @Test
    @Config(qualifiers = "+notnight")
    fun `a phone that turns dark takes the app with it while Como el teléfono is chosen`() {
        theme.choose(ThemeChoice.Phone)
        launch { scenario: ActivityScenario<MainActivity> ->
            typeOneAndTwo()
            assertEquals(LIGHT_GROUND, drawnGround())

            turnThePhoneDark(scenario)

            assertEquals(DARK_GROUND, drawnGround())
            scenario.onActivity { activity: MainActivity -> activity.assertWindowIs(DARK_GROUND, "dark phone") }
            assertTypedIsThere()
        }
    }

    private fun assertWindowsBeforeTheFirstFrame(groundByChoice: Map<ThemeChoice, String>) {
        for ([choice: ThemeChoice, ground: String] in groundByChoice) {
            theme.choose(choice)

            Robolectric.buildActivity(MainActivity::class.java).create().use { controller ->
                controller.get().assertWindowIs(ground, "$choice")
            }
        }
    }

    private fun Activity.assertWindowIs(ground: String, moment: String) {
        val isLight: Boolean = ground == LIGHT_GROUND
        val bars: WindowInsetsControllerCompat = WindowCompat.getInsetsController(window, window.decorView)

        assertEquals(ground, window.ground(), "ground, $moment")
        assertEquals(isLight, bars.isAppearanceLightStatusBars, "clock, $moment")
        assertEquals(isLight, bars.isAppearanceLightNavigationBars, "navigation, $moment")
    }

    private fun Window.ground(): String = hex((decorView.background as ColorDrawable).color)

    private fun assertDrawn(choice: ThemeChoice, ground: String) {
        theme.choose(choice)
        launch { assertEquals(ground, drawnGround(), "$choice") }
    }

    private fun drawnGround(): String {
        val screen: Bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        return hex(screen.getPixel(0, screen.height - 1))
    }

    private fun typeOneAndTwo() {
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("1").onFirst().performClick()
        composeRule.onAllNodesWithText("2").onFirst().performClick()
        assertTypedIsThere()
    }

    private fun assertTypedIsThere() {
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("S/\u00A012").assertIsDisplayed()
    }

    private fun turnThePhoneDark(scenario: ActivityScenario<MainActivity>) {
        RuntimeEnvironment.setQualifiers("+night")
        scenario.recreate()
        composeRule.waitForIdle()
    }

    private fun ActivityScenario<MainActivity>.current(): Activity {
        lateinit var current: Activity
        onActivity { activity: MainActivity -> current = activity }
        return current
    }

    private fun launch(check: (ActivityScenario<MainActivity>) -> Unit) {
        ActivityScenario.launch(MainActivity::class.java).use { scenario: ActivityScenario<MainActivity> ->
            composeRule.waitForIdle()
            check(scenario)
        }
    }

    private fun hex(color: Int): String = "#%08X".format(color)
}
