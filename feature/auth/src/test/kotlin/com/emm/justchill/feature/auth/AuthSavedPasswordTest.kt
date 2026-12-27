package com.emm.justchill.feature.auth

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.ResendConfirmationEmailUseCase
import com.emm.justchill.core.domain.auth.SignInUseCase
import com.emm.justchill.core.domain.auth.SignInWithGoogleUseCase
import com.emm.justchill.core.domain.auth.SignUpUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.ui.theme.EmmTheme
import io.mockk.mockk
import io.mockk.verify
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
    private lateinit var systemBack: OnBackPressedDispatcher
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

    private fun submitRefused() {
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("ana@ejemplo.com")
        passwordField().performTextInput("clave-segura-1")
        composeRule.onNode(hasText("Iniciar sesión") and hasClickAction()).performClick()
        composeRule.onNodeWithText("Credenciales incorrectas o sesión expirada").assertIsDisplayed()
    }

    private fun changeMode() {
        composeRule.onNodeWithText("¿No tienes cuenta? Créala").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun passwordField(): SemanticsNodeInteraction = composeRule.onAllNodes(hasSetTextAction())[1]

    private fun renderScreen() {
        val viewModel: AuthViewModel = refusedViewModel()
        composeRule.setContent {
            systemBack = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            CompositionLocalProvider(LocalAutofillManager provides autofillManager) {
                EmmTheme {
                    AuthScreen(onBack = { exits++ }, onOpenEmailApp = {}, vm = viewModel)
                }
            }
        }
    }

    private fun refusedViewModel(): AuthViewModel {
        val repository: AuthRepository = RefusingAuthRepository(DomainException.Unauthorized("refused"))
        return AuthViewModel(
            signIn = SignInUseCase(repository),
            signUp = SignUpUseCase(repository),
            signInWithGoogle = SignInWithGoogleUseCase(repository),
            resendConfirmationEmail = ResendConfirmationEmailUseCase(repository),
            googleServerClientId = "test-client-id",
            googleSignInLauncher = mockk(),
        )
    }
}
