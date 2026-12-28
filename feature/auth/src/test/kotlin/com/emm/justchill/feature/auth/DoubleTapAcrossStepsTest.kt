package com.emm.justchill.feature.auth

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WITHIN_A_DOUBLE_TAP_MILLIS: Long = 150L

private const val AFTER_A_DOUBLE_TAP_MILLIS: Long = 600L

private const val SIGN_IN: String = "Entra a tu cuenta"

private const val SIGN_UP: String = "Crea tu cuenta"

@RunWith(RobolectricTestRunner::class)
class DoubleTapAcrossStepsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var timesLeft: Int = 0

    @Test
    fun `a double tap on Entrar in Revisa tu correo stays on the sign-in`() {
        openCheckEmail()
        val entrar: Offset = centerOf("Entrar")

        tapTwice(entrar, apartMillis = WITHIN_A_DOUBLE_TAP_MILLIS)

        composeRule.onNodeWithText(SIGN_IN).assertIsDisplayed()
    }

    @Test
    fun `a second tap that comes later is a tap of its own`() {
        openCheckEmail()
        val entrar: Offset = centerOf("Entrar")

        tapTwice(entrar, apartMillis = AFTER_A_DOUBLE_TAP_MILLIS)

        composeRule.onNodeWithText(SIGN_UP).assertIsDisplayed()
    }

    @Test
    fun `a double tap on the arrow of Revisa tu correo stays in the page`() {
        openCheckEmail()
        val arrow: Offset =
            composeRule.onNodeWithContentDescription("Volver").fetchSemanticsNode().boundsInRoot.center

        tapTwice(arrow, apartMillis = WITHIN_A_DOUBLE_TAP_MILLIS)

        composeRule.onNodeWithText(SIGN_IN).assertIsDisplayed()
        assertEquals(0, timesLeft)
    }

    private fun tapTwice(position: Offset, apartMillis: Long) {
        composeRule.onRoot().performTouchInput {
            advanceEventTime(AFTER_A_DOUBLE_TAP_MILLIS)
            click(position)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(SIGN_IN).assertIsDisplayed()
        composeRule.onRoot().performTouchInput {
            advanceEventTime(apartMillis)
            click(position)
        }
        composeRule.waitForIdle()
    }

    private fun centerOf(label: String): Offset =
        composeRule.onNodeWithText(label).fetchSemanticsNode().boundsInRoot.center

    private fun openCheckEmail() {
        val unconfirmed = DomainException.ValidationError("refused", ValidationCode.EmailNotConfirmed)
        val vm: AuthViewModel = buildAuthViewModel(RefusingAuthRepository(unconfirmed))
        composeRule.setContent {
            EmmTheme { AuthScreen(onBack = { timesLeft++ }, onOpenEmailApp = {}, vm = vm) }
        }
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("ana@example.com")
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput("clave-segura-1")
        composeRule.onNodeWithText("Entrar").performClick()
        composeRule.onNodeWithText("Revisa tu correo").assertIsDisplayed()
    }
}
