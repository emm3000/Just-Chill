package com.emm.justchill.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.AnnotatedString
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AuthFormStepTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<AuthIntent> = mutableListOf()

    @Test
    fun `the password opens hidden`() {
        renderForm(AuthUiState.Form(password = PASSWORD))

        composeRule.onNode(draws(PASSWORD)).assertDoesNotExist()
    }

    @Test
    fun `the toggle shows the password`() {
        renderForm(AuthUiState.Form(password = PASSWORD))

        composeRule.onNodeWithContentDescription("Mostrar la contraseña").performScrollTo().performClick()

        composeRule.onNode(draws(PASSWORD)).assertExists()
    }

    @Test
    fun `a shown password hides again when the screen is recreated`() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { Form(AuthUiState.Form(password = PASSWORD)) }
        composeRule.onNodeWithContentDescription("Mostrar la contraseña").performScrollTo().performClick()

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNode(draws(PASSWORD)).assertDoesNotExist()
    }

    @Test
    fun `a refused email is announced on its field`() {
        renderForm(
            AuthUiState.Form(
                email = "hola@",
                failure = AuthFailure(AuthFailurePlace.Email, "Revisa el correo"),
            ),
        )

        composeRule.onNodeWithText("hola@").assert(announcesError("Revisa el correo"))
    }

    @Test
    fun `a submit in flight is announced as a disabled button`() {
        renderForm(AuthUiState.Form(submitting = Submitting.Email))

        composeRule.onNodeWithText("Entrando…").assertIsNotEnabled()
    }

    @Test
    fun `a submit in flight rests the Google button`() {
        renderForm(AuthUiState.Form(submitting = Submitting.Email))

        composeRule.onNodeWithText("Continuar con Google").assertIsNotEnabled()
    }

    @Test
    fun `a submit in flight rests the mode link`() {
        renderForm(AuthUiState.Form(submitting = Submitting.Email))

        composeRule.onNodeWithText("No tengo cuenta").assertIsNotEnabled()
    }

    @Test
    fun `the mode link asks to change the mode`() {
        renderForm(AuthUiState.Form())

        composeRule.onNodeWithText("No tengo cuenta").performClick()

        assertEquals(AuthIntent.ToggleMode, intents.single())
    }

    @Test
    fun `the Google button asks to sign in with Google`() {
        renderForm(AuthUiState.Form())

        composeRule.onNodeWithText("Continuar con Google").performScrollTo().performClick()

        assertEquals(AuthIntent.GoogleSignInClicked, intents.single())
    }

    private fun draws(text: String): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(text))

    private fun announcesError(message: String): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.Error, message)

    private fun renderForm(state: AuthUiState.Form) {
        composeRule.setContent { Form(state) }
    }

    @Composable
    private fun Form(state: AuthUiState.Form) {
        EmmTheme {
            AuthFormStep(
                state = state,
                onIntent = { intent -> intents.add(intent) },
                showGoogleSignIn = true,
                onBack = {},
            )
        }
    }

    private companion object {
        const val PASSWORD: String = "clave-segura-1"
    }
}
