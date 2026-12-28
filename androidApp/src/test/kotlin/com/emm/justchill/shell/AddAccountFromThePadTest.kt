package com.emm.justchill.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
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

private const val ADD_ACCOUNT_TITLE: String = "Con qué pagas"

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
    fun `the page to add an account opens over a pad that a shortcut left above it`() {
        host.saveASpend()
        var requestId: Int by mutableIntStateOf(0)
        var shortcut: ShortcutIntent by mutableStateOf(ShortcutIntent())
        composeRule.setContent {
            KoinIsolatedContext(host.app) { AppNavHost(shortcut = shortcut, shortcutRequestId = requestId) }
        }
        openThePageFromAnEditedMovement()
        shortcut = ShortcutIntent(action = ACTION_ADD_TRANSACTION)
        requestId = 1
        composeRule.waitUntilDrawn(hasContentDescription("Con qué: Yape"))
        composeRule.onNodeWithContentDescription("5").performClick()

        composeRule.onNodeWithContentDescription("Con qué: Yape").performClick()
        composeRule.onNodeWithContentDescription("Agregar otra").performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasText(ADD_ACCOUNT_TITLE))
        composeRule.onNodeWithContentDescription("Volver").performClick()

        composeRule.waitUntilDrawn(hasContentDescription("Cerrar"))
        composeRule.onNodeWithContentDescription("S/\u00A05", substring = true).assertIsDisplayed()
    }

    private fun openThePageFromAnEditedMovement() {
        composeRule.tapOnceDrawn(hasContentDescription("Menú,", substring = true))
        composeRule.tapOnceDrawn(hasText("Yape") and hasClickAction())
        composeRule.tapOnceDrawn(hasText("Agregar otra cuenta"))
        composeRule.waitUntilDrawn(hasText(ADD_ACCOUNT_TITLE))
    }
}
