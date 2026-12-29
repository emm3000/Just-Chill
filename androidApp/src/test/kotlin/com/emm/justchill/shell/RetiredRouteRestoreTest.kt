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
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.feature.account.AccountsRoute
import com.emm.justchill.feature.account.AddAccountRoute
import com.emm.justchill.feature.loan.LoansRoute
import com.emm.justchill.feature.onboarding.WelcomeRoute
import com.emm.justchill.feature.profile.ProfileRoute
import kotlinx.serialization.Serializable
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val MANIFESTO: String = "com.emm.justchill.feature.onboarding.ManifestoRoute"
private const val OLD_LIST: String = "com.emm.justchill.feature.transaction.SeeTransactionRoute"
private const val NAME_OF_NO_CLASS: String = "a0.gone"
private const val FIVE_SOLES: String = "S/\u00A05"
private const val OPEN_TAB_AND_ITS_ROOT: Int = 2

@Serializable
internal object NoRoute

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
        composeRule.openDeudas()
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

    @Test
    fun `an app whose saved routes all have unknown class names opens on Inicio`() {
        assertOpensOnInicio(routesSavedAs = NAME_OF_NO_CLASS)
    }

    @Test
    fun `an app whose saved routes have the name of a class that cannot be saved opens on Inicio`() {
        assertOpensOnInicio(routesSavedAs = Any::class.java.name)
    }

    @Test
    fun `an app whose saved routes have the name of a serializable class that is no route opens on Inicio`() {
        assertOpensOnInicio(routesSavedAs = NoRoute::class.java.name)
    }

    @Test
    fun `a selected tab saved under the name of a page that is no tab opens on Inicio`() {
        openApp()
        composeRule.openDeudas()
        composeRule.tab("Deudas").assertIsSelected()

        val renamed: Int = restoreRenaming(LoansRoute::class.java.name, to = WelcomeRoute::class.java.name)

        assertEquals(OPEN_TAB_AND_ITS_ROOT, renamed)
        composeRule.tab("Inicio").assertIsSelected()
    }

    private fun assertOpensOnInicio(routesSavedAs: String) {
        openApp()
        composeRule.openDeudas()
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.onNodeWithContentDescription("Cerrar").assertIsDisplayed()

        val renamed: Int = restoreRenaming(to = routesSavedAs) { true }

        val openRoutes: Int = TAB_ROUTES.size + 1
        val selectedTab: Int = 1
        assertEquals(openRoutes + selectedTab, renamed)
        composeRule.onNodeWithContentDescription("Cerrar").assertDoesNotExist()
        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `an app left on Cuentas while it was a tab comes back on Inicio`() = comesBackOnInicioFrom(AccountsRoute)

    @Test
    fun `an app left on Más while it was a tab comes back on Inicio`() = comesBackOnInicioFrom(ProfileRoute)

    @Test
    fun `debts opened over Inicio before they had a place come back on Inicio`() {
        host.saveASpend()
        openApp()
        composeRule.openAjustes()

        val renamed: Int = restoreRenaming(ProfileRoute::class.java.name, to = LoansRoute::class.java.name)

        assertEquals(1, renamed)
        composeRule.waitUntilDrawn(hasText("Gastaste", substring = true))
        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `a movement saved behind a second Inicio comes back in sight`() {
        host.saveASpend()
        openApp()
        composeRule.openFromInicio("Menú")
        composeRule.tapOnceDrawn(hasText("Yape") and hasClickAction())
        composeRule.tapOnceDrawn(hasText("Agregar otra cuenta"))
        composeRule.waitUntilDrawn(hasText("Con qué pagas"))

        val renamed: Int = restoreRenaming(AddAccountRoute::class.java.name, to = HOME_ROUTE::class.java.name)

        assertEquals(1, renamed)
        composeRule.waitUntilDrawn(hasContentDescription("Borrar gasto"))
        composeRule.onNodeWithContentDescription("Borrar gasto").assertIsDisplayed()
    }

    private fun comesBackOnInicioFrom(formerTab: AppRoute) {
        openApp()
        composeRule.openDeudas()

        val renamed: Int = restoreRenaming(LoansRoute::class.java.name, to = formerTab::class.java.name)

        assertEquals(OPEN_TAB_AND_ITS_ROOT, renamed)
        composeRule.tab("Inicio").assertIsSelected()
        composeRule.openDeudas()
        composeRule.waitUntilDrawn(hasText("Cuentas claras"))
        composeRule.onNodeWithText("Cuentas claras").assertIsDisplayed()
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

    private fun restoreRenaming(routeClass: String, to: String): Int =
        restoreRenaming(to) { saved: String -> saved == routeClass }

    private fun restoreRenaming(to: String, isRenamed: (String) -> Boolean): Int {
        val saved: Map<String, List<Any?>> = composeRule.runOnUiThread {
            checkNotNull(registry).performSave().also { registry = null }
        }
        composeRule.waitForIdle()
        val retiredRoutes: List<Bundle> = saved.values.flatten()
            .map { value: Any? -> if (value is State<*>) value.value else value }
            .filterIsInstance<Bundle>()
            .flatMap { stack: Bundle -> stack.withNested() }
            .filter { bundle: Bundle -> bundle.getString("type")?.let(isRenamed) == true }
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
