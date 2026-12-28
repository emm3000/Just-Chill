package com.emm.justchill.feature.auth

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AuthErrorPlacementTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var window: Window by mutableStateOf(Window(size = CLOSED_KEYBOARD, fontScale = 1f))
    private var refusal: DomainException =
        DomainException.ValidationError("refused", ValidationCode.TooManyAttempts)

    @Test
    fun `a failure sits whole right above the submit button in every window`() {
        renderScreen()

        WINDOWS.forEach { shown: Window ->
            window = shown
            submitRefused()

            val message: SemanticsNode = message().assertIsDisplayed().fetchSemanticsNode()
            val shownMessage: Rect = message.boundsInRoot
            val button: Rect = submitButton().assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val gap: Float = button.top - shownMessage.bottom

            assertEquals(message.size.height.toFloat(), shownMessage.height, 1f, "$shown: message cut")
            assertTrue(gap in 0f..NEAR_THE_BUTTON_PX, "$shown: message $shownMessage, button $button")
        }
    }

    @Test
    fun `a failure leaves the focused password on screen up to font scale 1,3`() {
        renderScreen()

        WINDOWS.filter { it.fontScale <= LARGEST_PROMISED_FONT_SCALE }.forEach { shown: Window ->
            window = shown
            submitRefused()

            val password: SemanticsNode = passwordField().assertIsDisplayed().fetchSemanticsNode()

            assertEquals(password.size.height.toFloat(), password.boundsInRoot.height, 1f, "$shown: password cut")
        }
    }

    @Test
    fun `a failure never moves the submit button`() {
        renderScreen()

        WINDOWS.forEach { shown: Window ->
            window = shown
            composeRule.waitForIdle()
            val before: Rect = submitButton().fetchSemanticsNode().boundsInRoot

            submitRefused()

            message().assertIsDisplayed()
            assertEquals(before, submitButton().fetchSemanticsNode().boundsInRoot, "$shown")
        }
    }

    @Test
    fun `the longest refused sign-up sits whole right above its button in every window`() {
        refusal = DomainException.RemoteRejected("rejected", statusCode = 422, cause = IllegalStateException("boom"))
        renderScreen()

        WINDOWS.forEach { shown: Window ->
            window = shown
            composeRule.onNodeWithText("No tengo cuenta").performClick()
            fillFields()
            val button: SemanticsNodeInteraction = composeRule.onNodeWithText("Crear cuenta")
            button.performClick()

            val message: SemanticsNode =
                composeRule.onNodeWithText(AuthMessage.AccountNotCreated.text, useUnmergedTree = true)
                    .assertIsDisplayed()
                    .fetchSemanticsNode()
            val gap: Float = button.fetchSemanticsNode().boundsInRoot.top - message.boundsInRoot.bottom

            assertEquals(message.size.height.toFloat(), message.boundsInRoot.height, 1f, "$shown: message cut")
            assertTrue(gap in 0f..NEAR_THE_BUTTON_PX, "$shown: gap $gap")
        }
    }

    @Test
    fun `a Google failure sits whole right under its button up to font scale 1,3`() {
        renderScreen()

        WINDOWS.filter { it.fontScale <= LARGEST_PROMISED_FONT_SCALE }.forEach { shown: Window ->
            window = shown
            val google: SemanticsNodeInteraction = composeRule.onNodeWithText("Continuar con Google")
            google.performScrollTo().performClick()

            val message: SemanticsNode =
                composeRule.onNodeWithText(AuthMessage.GoogleAccountUnavailable.text, useUnmergedTree = true)
                    .assertIsDisplayed()
                    .fetchSemanticsNode()
            val button: SemanticsNode = google.fetchSemanticsNode()
            val gap: Float = message.positionInRoot.y - button.positionInRoot.y - button.size.height

            assertEquals(message.size.height.toFloat(), message.boundsInRoot.height, 1f, "$shown: message cut")
            assertTrue(gap in 0f..NEAR_THE_BUTTON_PX, "$shown: gap $gap")
        }
    }

    @Test
    fun `the regions that announce a failure stand before it is there`() {
        renderScreen()

        val emptyRegions: SemanticsMatcher =
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite) and
                SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription)
        val submitArea: Rect = submitButton().fetchSemanticsNode().boundsInRoot
        val google: Rect = composeRule.onNodeWithText("Continuar con Google").fetchSemanticsNode().boundsInRoot
        val tops: List<Float> = composeRule.onAllNodes(emptyRegions).fetchSemanticsNodes().map { it.positionInRoot.y }

        assertTrue(tops.any { it in google.bottom..google.bottom + NEAR_THE_BUTTON_PX }, "Google $google, $tops")
        assertTrue(tops.any { it in submitArea.top - 2 * NEAR_THE_BUTTON_PX..submitArea.top }, "$submitArea, $tops")
    }

    @Test
    fun `a failure is announced when it shows`() {
        renderScreen()

        submitRefused()

        val isAnnounced: SemanticsMatcher =
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        composeRule.onNode(hasText(REFUSED) and hasAnyAncestor(isAnnounced), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `a failure stays until the next try`() {
        renderScreen()
        submitRefused()

        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_NOTICE_MILLIS)

        message().assertIsDisplayed()
    }

    private fun fillFields() {
        emailField().performTextInput("ana@ejemplo.com")
        passwordField().performScrollTo().performClick()
        passwordField().performTextInput("clave-segura-1")
    }

    private fun submitRefused() {
        fillFields()
        submitButton().performClick()
        composeRule.waitForIdle()
    }

    private fun message(): SemanticsNodeInteraction = composeRule.onNodeWithText(REFUSED, useUnmergedTree = true)

    private fun submitButton(): SemanticsNodeInteraction = composeRule.onNode(hasText("Entrar") and hasClickAction())

    private fun emailField(): SemanticsNodeInteraction = composeRule.onAllNodes(hasSetTextAction())[0]

    private fun passwordField(): SemanticsNodeInteraction = composeRule.onAllNodes(hasSetTextAction())[1]

    private fun renderScreen() {
        composeRule.setContent {
            val density: Float = LocalDensity.current.density
            key(window) {
                val refused: AuthViewModel = remember { refusedViewModel() }
                CompositionLocalProvider(LocalDensity provides Density(density, window.fontScale)) {
                    EmmTheme {
                        Box(modifier = Modifier.requiredSize(window.size)) {
                            AuthScreen(onBack = {}, onOpenEmailApp = {}, vm = refused)
                        }
                    }
                }
            }
        }
    }

    private fun refusedViewModel(): AuthViewModel =
        buildAuthViewModel(RefusingAuthRepository(refusal), answerGoogle = { GoogleSignInResult.NoCredentials })

    private data class Window(val size: DpSize, val fontScale: Float)

    private companion object {
        const val REFUSED: String = "Van muchos intentos seguidos. Espera unos minutos y vuelve a intentar"
        const val LONGER_THAN_A_NOTICE_MILLIS: Long = 60_000L
        const val NEAR_THE_BUTTON_PX: Float = 16f
        const val LARGEST_PROMISED_FONT_SCALE: Float = 1.3f
        val CLOSED_KEYBOARD: DpSize = DpSize(360.dp, 640.dp)
        val OPEN_KEYBOARD: DpSize = DpSize(360.dp, 312.dp)
        val WINDOWS: List<Window> = listOf(CLOSED_KEYBOARD, OPEN_KEYBOARD).flatMap { size: DpSize ->
            listOf(1f, 1.3f, 2f).map { fontScale: Float -> Window(size, fontScale) }
        }
    }
}
