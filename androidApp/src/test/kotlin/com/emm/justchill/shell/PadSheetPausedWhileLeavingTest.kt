package com.emm.justchill.shell

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private class PausableApp : LifecycleOwner {
    override val lifecycle: LifecycleRegistry = LifecycleRegistry.createUnsafe(this)
}

@RunWith(RobolectricTestRunner::class)
class PadSheetPausedWhileLeavingTest {

    @get:Rule(order = 0)
    val host = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val app = PausableApp()

    @Test
    fun `Nueva opens its page after a pause that stopped it`() {
        openThePad()
        composeRule.onNodeWithContentDescription("Más categorías").performClick()

        pauseWhileLeavingBy("Nueva categoría")
        button("Nueva categoría").assertIsDisplayed().performClick()

        composeRule.onNodeWithText("ej. Comida").assertIsDisplayed()
    }

    @Test
    fun `Otra opens its page after a pause that stopped it`() {
        openThePad()
        composeRule.onNodeWithContentDescription("Con qué: Yape").performClick()

        pauseWhileLeavingBy("Agregar otra")
        button("Agregar otra").assertIsDisplayed().performClick()

        composeRule.onNodeWithText("Con qué pagas").assertIsDisplayed()
    }

    private fun pauseWhileLeavingBy(label: String) {
        val leaving: SemanticsNodeInteraction = button(label)
        composeRule.mainClock.autoAdvance = false
        leaving.performClick()
        moveTo(Lifecycle.State.STARTED)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        moveTo(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()
    }

    private fun button(label: String): SemanticsNodeInteraction =
        composeRule.onNodeWithContentDescription(label).performScrollTo()

    private fun moveTo(state: Lifecycle.State) {
        composeRule.runOnUiThread { app.lifecycle.currentState = state }
    }

    private fun openThePad() {
        runBlocking { host.get<AccountRepository>().create(AccountUpsert(AccountId("yape"), "Yape")) }
        moveTo(Lifecycle.State.RESUMED)
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides app) {
                KoinIsolatedContext(host.app) { AppNavHost() }
            }
        }
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Con qué: Yape"))
    }
}
