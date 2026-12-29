package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class AddAccountFromThePadTest {

    @get:Rule(order = 0)
    val host = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `an account added from the pad brings the pad back with it`() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.tapOnceDrawn(hasText("Crear cuenta"))

        composeRule.tapOnceDrawn(hasText("Yape"))

        composeRule.waitUntilDrawn(hasContentDescription("Cerrar"))
        composeRule.waitUntilDrawn(hasText("Yape"))
        composeRule.onNodeWithText("Yape").assertIsDisplayed()
    }

    @Test
    fun `an account added from the sheet of the pad is the one it pays with`() {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.tapOnceDrawn(hasContentDescription("Con qué: Yape"))
        composeRule.onNodeWithContentDescription("Agregar otra").performScrollTo().performClick()

        composeRule.tapOnceDrawn(hasText("Plin"))

        composeRule.waitUntilDrawn(hasContentDescription("Cerrar"))
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Con qué: Plin").assertIsDisplayed()
    }
}
