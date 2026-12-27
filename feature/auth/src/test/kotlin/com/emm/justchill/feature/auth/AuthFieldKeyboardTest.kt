package com.emm.justchill.feature.auth

import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.autofill.AutofillManager
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.ui.theme.EmmTheme
import io.mockk.mockk
import io.mockk.verify
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AuthFieldKeyboardTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<AuthIntent> = mutableListOf()
    private val editors: MutableList<EditorInfo> = mutableListOf()
    private val autofillManager: AutofillManager = mockk(relaxed = true)
    private var mode: AuthMode by mutableStateOf(AuthMode.SignIn)

    @Test
    fun `the email's keyboard action moves to the password`() {
        renderForm()
        emailField().performScrollTo().performClick()

        emailField().performImeAction()

        passwordField().assertIsFocused()
    }

    @Test
    fun `the password's keyboard action submits in every mode`() {
        renderForm()

        AuthMode.entries.forEach { shown: AuthMode ->
            intents.clear()
            mode = shown
            passwordField().performScrollTo().performClick()

            passwordField().performImeAction()

            assertEquals(listOf<AuthIntent>(AuthIntent.Submit), intents, shown.name)
        }
    }

    @Test
    fun `the email's keyboard does not autocorrect`() {
        renderForm()

        emailField().performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(0, editors.last().inputType and InputType.TYPE_TEXT_FLAG_AUTO_CORRECT)
    }

    @Test
    fun `signing in asks a password manager for the saved pair`() {
        renderForm()

        assertEquals(listOf(ContentType.Username, ContentType.Password), autofillHints())
    }

    @Test
    fun `registering offers a password manager a new pair`() {
        renderForm()

        mode = AuthMode.SignUp

        assertEquals(listOf(ContentType.NewUsername, ContentType.NewPassword), autofillHints())
    }

    @Test
    fun `changing the mode makes a password manager read the hints again`() {
        renderForm()

        composeRule.onNodeWithText("¿No tienes cuenta? Créala").performScrollTo().performClick()

        verify(exactly = 1) { autofillManager.cancel() }
    }

    private fun autofillHints(): List<ContentType?> =
        fields().fetchSemanticsNodes().map { it.config.getOrNull(SemanticsProperties.ContentType) }

    private fun emailField(): SemanticsNodeInteraction = fields()[0]

    private fun passwordField(): SemanticsNodeInteraction = fields()[1]

    private fun fields(): SemanticsNodeInteractionCollection = composeRule.onAllNodes(hasSetTextAction())

    private fun renderForm() {
        composeRule.setContent {
            CompositionLocalProvider(LocalAutofillManager provides autofillManager) {
                RecordEditors {
                    EmmTheme {
                        AuthFormStep(
                            state = AuthUiState.Form(mode = mode),
                            onIntent = { intent -> intents.add(intent) },
                            showGoogleSignIn = true,
                            snackbarHostState = SnackbarHostState(),
                        )
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    private fun RecordEditors(content: @Composable () -> Unit) {
        InterceptPlatformTextInput(
            interceptor = { request, nextHandler ->
                val editor = EditorInfo()
                request.createInputConnection(editor)
                editors.add(editor)
                nextHandler.startInputMethod(request)
            },
            content = content,
        )
    }
}
