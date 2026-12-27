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
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.ResendConfirmationEmailUseCase
import com.emm.justchill.core.domain.auth.SignInUseCase
import com.emm.justchill.core.domain.auth.SignInWithGoogleUseCase
import com.emm.justchill.core.domain.auth.SignUpUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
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

    @Test
    fun `an error stays off the submit button in every window`() {
        renderScreen()

        WINDOWS.forEach { shown: Window ->
            window = shown
            submitRefused()

            val message: Rect = message().assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val button: Rect = submitButton().assertIsDisplayed().fetchSemanticsNode().boundsInRoot

            assertTrue(message.bottom <= button.top, "$shown: message $message, button $button")
        }
    }

    @Test
    fun `an error leaves the focused password on screen in every window`() {
        renderScreen()

        WINDOWS.forEach { shown: Window ->
            window = shown
            submitRefused()

            val message: Rect = message().assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val password: SemanticsNode = passwordField().assertIsDisplayed().fetchSemanticsNode()
            val shownPassword: Rect = password.boundsInRoot

            assertTrue(shownPassword.bottom <= message.top, "$shown: password $shownPassword, message $message")
            assertEquals(password.size.height.toFloat(), shownPassword.height, 1f, "$shown: password cut")
        }
    }

    @Test
    fun `an error is announced when it shows`() {
        renderScreen()

        submitRefused()

        val isAnnounced: SemanticsMatcher =
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        composeRule.onNode(hasText(REFUSED) and hasAnyAncestor(isAnnounced), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `an error leaves by itself`() {
        renderScreen()
        submitRefused()
        message().assertIsDisplayed()

        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_MESSAGE_MILLIS)

        message().assertDoesNotExist()
    }

    private fun submitRefused() {
        emailField().performTextInput("ana@ejemplo.com")
        passwordField().performScrollTo().performClick()
        passwordField().performTextInput("clave-segura-1")
        submitButton().performClick()
        composeRule.waitForIdle()
    }

    private fun message(): SemanticsNodeInteraction = composeRule.onNodeWithText(REFUSED)

    private fun submitButton(): SemanticsNodeInteraction =
        composeRule.onNode(hasText("Iniciar sesión") and hasClickAction())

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

    private fun refusedViewModel(): AuthViewModel {
        val longestRefusal: DomainException =
            DomainException.RemoteRejected("rejected", statusCode = 500, cause = IllegalStateException("boom"))
        val repository: AuthRepository = RefusingAuthRepository(longestRefusal)
        return AuthViewModel(
            signIn = SignInUseCase(repository),
            signUp = SignUpUseCase(repository),
            signInWithGoogle = SignInWithGoogleUseCase(repository),
            resendConfirmationEmail = ResendConfirmationEmailUseCase(repository),
            googleServerClientId = "test-client-id",
            googleSignInLauncher = CancelledGoogleSignInLauncher(),
        )
    }

    private class CancelledGoogleSignInLauncher : GoogleSignInLauncher {
        override suspend fun signIn(serverClientId: String): GoogleSignInResult = GoogleSignInResult.Cancelled
    }

    private data class Window(val size: DpSize, val fontScale: Float)

    private companion object {
        const val REFUSED: String = "El servidor rechazó la operación — vuelve a intentar más tarde"
        const val LONGER_THAN_A_MESSAGE_MILLIS: Long = 11_000L
        val CLOSED_KEYBOARD: DpSize = DpSize(360.dp, 640.dp)
        val OPEN_KEYBOARD: DpSize = DpSize(360.dp, 312.dp)
        val WINDOWS: List<Window> = listOf(CLOSED_KEYBOARD, OPEN_KEYBOARD).flatMap { size: DpSize ->
            listOf(1f, 1.3f, 2f).map { fontScale: Float -> Window(size, fontScale) }
        }
    }
}
