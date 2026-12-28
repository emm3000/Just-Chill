package com.emm.justchill.feature.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val RESEND: String = "Enviar otra vez"

private const val SENT_AGAIN: String = "Te lo mandamos otra vez"

@RunWith(RobolectricTestRunner::class)
class CheckEmailStepTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<AuthIntent> = mutableListOf()
    private val waiting: AuthUiState.CheckEmail = AuthUiState.CheckEmail(email = "ana@correo.com")
    private var state: AuthUiState.CheckEmail by mutableStateOf(waiting)

    @Test
    fun `each button asks for what it names`() {
        renderStep()

        listOf(RESEND, "Abrir mi correo", "Entrar").forEach { label: String ->
            composeRule.onNodeWithText(label).performClick()
        }

        val asked: List<AuthIntent> = listOf(AuthIntent.ResendEmail, AuthIntent.OpenEmailApp, AuthIntent.BackToSignIn)
        assertEquals(asked, intents)
    }

    @Test
    fun `a link being sent keeps the word of its button`() {
        state = waiting.copy(isResending = true)
        renderStep()

        composeRule.onNodeWithText(RESEND).assertIsNotEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "En curso"))
    }

    @Test
    fun `a link sent again takes the place of its button during the wait`() {
        renderStep()
        composeRule.onNodeWithText(RESEND).assertExists()

        state = waiting.copy(canResend = false)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(RESEND).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(SENT_AGAIN).assertExists()
    }

    @Test
    fun `a link sent again is announced`() {
        renderStep()

        state = waiting.copy(canResend = false)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(SENT_AGAIN)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `the regions that announce a resend stand before they have words`() {
        renderStep()

        val emptyRegions: SemanticsMatcher =
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite) and
                SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription)

        composeRule.onAllNodes(emptyRegions).assertCountEquals(2)
    }

    @Test
    fun `a failed resend is said under its button without moving it`() {
        renderStep()
        val before: DpRect = composeRule.onNodeWithText(RESEND).getUnclippedBoundsInRoot()

        state = waiting.copy(resendFailure = AuthMessage.LinkNotSent.text, failureCount = 1)
        composeRule.waitForIdle()

        val button: DpRect = composeRule.onNodeWithText(RESEND).getUnclippedBoundsInRoot()
        val failure: DpRect =
            composeRule.onNodeWithText(AuthMessage.LinkNotSent.text, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(before, button)
        assertTrue(failure.top >= button.bottom, "failure $failure, button $button")
    }

    private fun renderStep() {
        composeRule.setContent {
            EmmTheme {
                CheckEmailStep(state = state, onIntent = { intent -> intents.add(intent) }, onBack = {})
            }
        }
    }
}
