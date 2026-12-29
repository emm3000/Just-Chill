package com.emm.justchill.feature.auth

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.autofill.AutofillManager
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.ui.theme.EmmTheme
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AuthSavedPasswordTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val autofillManager: AutofillManager = mockk(relaxed = true)
    private val googleAccount: GoogleSignInResult = GoogleSignInResult.Success(idToken = "token", rawNonce = "nonce")
    private lateinit var systemBack: OnBackPressedDispatcher
    private val repository = RefusingAuthRepository(
        DomainException.ValidationError("refused", ValidationCode.CredentialsMismatch),
    )
    private var answerGoogle: suspend () -> GoogleSignInResult = { GoogleSignInResult.Cancelled }
    private var exits: Int = 0

    @Test
    fun `leaving from the bar after a refusal saves no password`() {
        renderScreen()
        submitRefused()

        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { autofillManager.cancel() }
        assertEquals(1, exits)
    }

    @Test
    fun `leaving with the system back after a refusal saves no password`() {
        renderScreen()
        submitRefused()

        composeRule.runOnUiThread { systemBack.onBackPressed() }
        composeRule.waitForIdle()

        verify(exactly = 1) { autofillManager.cancel() }
        assertEquals(1, exits)
    }

    @Test
    fun `leaving with a refused password already cleared saves no password`() {
        renderScreen()
        submitRefused()
        passwordField().performTextClearance()
        composeRule.waitForIdle()

        composeRule.runOnUiThread { systemBack.onBackPressed() }
        composeRule.waitForIdle()

        verify(exactly = 1) { autofillManager.cancel() }
        assertEquals(1, exits)
    }

    @Test
    fun `signing in with Google after a refusal saves no password`() {
        answerGoogle = { googleAccount }
        renderScreen()
        submitRefused()
        repository.isRefusing = false

        tapGoogle()

        verify(exactly = 1) { autofillManager.cancel() }
        assertEquals(1, exits)
    }

    @Test
    fun `a password submitted while Google answers does not make the refused one savable`() {
        val held: CompletableDeferred<GoogleSignInResult> = CompletableDeferred()
        answerGoogle = { held.await() }
        renderScreen()
        submitRefused()
        repository.isRefusing = false
        tapGoogle()

        passwordField().performImeAction()
        held.complete(googleAccount)
        composeRule.waitForIdle()

        verify(exactly = 1) { autofillManager.cancel() }
        assertEquals(1, exits)
    }

    @Test
    fun `a letter told after the Google tap does not make the refused password savable`() {
        val held: CompletableDeferred<GoogleSignInResult> = CompletableDeferred()
        answerGoogle = { held.await() }
        renderScreen()
        submitRefused()
        repository.isRefusing = false

        composeRule.inOneFrame(
            passwordField().typing("2"),
            ::applyWhatWasTyped,
            composeRule.onNodeWithText("Continuar con Google").tapping(),
        )
        held.complete(googleAccount)
        composeRule.waitForIdle()

        verify(exactly = 1) { autofillManager.cancel() }
        assertEquals(1, exits)
    }

    @Test
    fun `signing in with the password after giving up on Google keeps the pair savable`() {
        renderScreen()
        submitRefused()
        tapGoogle()
        repository.isRefusing = false

        submitButton().performClick()
        composeRule.waitForIdle()

        verify(exactly = 0) { autofillManager.cancel() }
        assertEquals(1, exits)
    }

    @Test
    fun `a refusal keeps the pair savable for the next try`() {
        renderScreen()

        submitRefused()

        verify(exactly = 0) { autofillManager.cancel() }
    }

    @Test
    fun `changing the mode with no password starts the password manager over`() {
        renderScreen()
        passwordField().performScrollTo().performClick()
        passwordField().assertIsFocused()

        changeMode()

        verify(exactly = 1) { autofillManager.cancel() }
        passwordField().assertIsNotFocused()
    }

    @Test
    fun `changing the mode keeps a typed pair savable`() {
        renderScreen()
        passwordField().performTextInput("clave-segura-1")

        changeMode()

        verify(exactly = 0) { autofillManager.cancel() }
    }

    @Test
    fun `a password whose first letter comes in the frame of the mode change stays savable`() {
        renderScreen()

        composeRule.inOneFrame(
            passwordField().typing("c"),
            composeRule.onNodeWithText("No tengo cuenta").tapping(),
        )

        verify(exactly = 0) { autofillManager.cancel() }
    }

    private fun applyWhatWasTyped(): Boolean {
        Snapshot.sendApplyNotifications()
        return true
    }

    private fun submitRefused() {
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("ana@ejemplo.com")
        passwordField().performTextInput("clave-segura-1")
        submitButton().performClick()
        composeRule.onNodeWithText("El correo o la contraseña no coinciden").assertIsDisplayed()
    }

    private fun tapGoogle() {
        composeRule.onNodeWithText("Continuar con Google").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun submitButton(): SemanticsNodeInteraction = composeRule.onNode(hasText("Entrar") and hasClickAction())

    private fun changeMode() {
        composeRule.onNodeWithText("No tengo cuenta").performClick()
        composeRule.waitForIdle()
    }

    private fun passwordField(): SemanticsNodeInteraction = composeRule.onAllNodes(hasSetTextAction())[1]

    private fun renderScreen() {
        val viewModel: AuthViewModel = buildAuthViewModel(repository) { answerGoogle() }
        composeRule.setContent {
            systemBack = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            CompositionLocalProvider(LocalAutofillManager provides autofillManager) {
                EmmTheme {
                    AuthScreen(onBack = { exits++ }, onOpenEmailApp = {}, vm = viewModel)
                }
            }
        }
    }
}
