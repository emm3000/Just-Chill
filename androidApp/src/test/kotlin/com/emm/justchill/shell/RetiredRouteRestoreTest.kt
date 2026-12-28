package com.emm.justchill.shell

import android.os.Bundle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.feature.onboarding.WelcomeRoute
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val MANIFESTO: String = "com.emm.justchill.feature.onboarding.ManifestoRoute"
private const val OLD_LIST: String = "com.emm.justchill.feature.transaction.SeeTransactionRoute"
private const val FIVE_SOLES: String = "S/\u00A05"
private const val OPEN_TAB_AND_ITS_ROOT: Int = 2

@RunWith(RobolectricTestRunner::class)
class RetiredRouteRestoreTest {

    @get:Rule(order = 0)
    val host = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var registry: SaveableStateRegistry? by mutableStateOf(SaveableStateRegistry(emptyMap()) { true })

    @Test
    fun `an app left on the manifesto comes back on the welcome page`() {
        host.get<AppPreferences>().firstLaunchSeen = false
        openApp()
        composeRule.onNodeWithText("Anotar mi primer gasto").assertIsDisplayed()

        val renamed: Int = restoreRenaming(WelcomeRoute::class.java.name, to = MANIFESTO)

        assertEquals(1, renamed)
        composeRule.onNodeWithText("Anotar mi primer gasto").assertIsDisplayed()
    }

    @Test
    fun `a retired route in one tab leaves the draft of another tab`() {
        openApp()
        composeRule.tab("Más").performClick()
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.onNodeWithContentDescription("5").performClick()
        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()

        val renamed: Int = restoreRenaming(HOME_ROUTE::class.java.name, to = MANIFESTO)

        assertEquals(1, renamed)
        composeRule.waitUntilDrawn(hasContentDescription("Cerrar"))
        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
    }

    @Test
    fun `an app left on the old list comes back on Inicio`() {
        host.saveASpend()
        openApp()
        composeRule.waitUntilDrawn(hasText("Gastaste", substring = true))

        val renamed: Int = restoreRenaming(HOME_ROUTE::class.java.name, to = OLD_LIST)

        assertEquals(OPEN_TAB_AND_ITS_ROOT, renamed)
        composeRule.waitUntilDrawn(hasText("Gastaste", substring = true))
        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `an app left on a movement over the old list comes back on Inicio`() {
        host.saveASpend()
        openApp()
        composeRule.openFromInicio("Menú")
        composeRule.waitUntilDrawn(hasContentDescription("Borrar gasto"))

        val renamed: Int = restoreRenaming(HOME_ROUTE::class.java.name, to = OLD_LIST)

        assertEquals(OPEN_TAB_AND_ITS_ROOT, renamed)
        composeRule.waitUntilDrawn(hasText("Gastaste", substring = true))
        composeRule.tab("Inicio").assertIsSelected()
    }

    private fun openApp() {
        composeRule.setContent {
            registry?.let { current ->
                CompositionLocalProvider(LocalSaveableStateRegistry provides current) {
                    KoinIsolatedContext(host.app) { AppNavHost() }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun restoreRenaming(routeClass: String, to: String): Int {
        val saved: Map<String, List<Any?>> = composeRule.runOnUiThread {
            checkNotNull(registry).performSave().also { registry = null }
        }
        composeRule.waitForIdle()
        val retiredRoutes: List<Bundle> = saved.values.flatten()
            .map { value: Any? -> if (value is State<*>) value.value else value }
            .filterIsInstance<Bundle>()
            .flatMap { stack: Bundle -> stack.withNested() }
            .filter { bundle: Bundle -> bundle.getString("type") == routeClass }
        retiredRoutes.forEach { route: Bundle ->
            route.putString("type", to)
            route.putBundle("value", Bundle())
        }
        composeRule.runOnUiThread { registry = SaveableStateRegistry(saved) { true } }
        composeRule.waitForIdle()
        return retiredRoutes.size
    }

    private fun Bundle.withNested(): List<Bundle> =
        listOf(this) + keySet().mapNotNull { key: String -> getBundle(key) }.flatMap { nested -> nested.withNested() }
}
