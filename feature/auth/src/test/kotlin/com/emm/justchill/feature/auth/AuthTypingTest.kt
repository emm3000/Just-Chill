package com.emm.justchill.feature.auth

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val EMAIL: String = "ana@example.com"
private const val PASSWORD: String = "clave-segura-1"
private const val LONGER_THAN_THE_WAIT_TO_TELL_MS: Long = 1_000

@RunWith(RobolectricTestRunner::class)
class AuthTypingTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val repository = RefusingAuthRepository(
        DomainException.ValidationError("refused", ValidationCode.CredentialsMismatch),
    )
    private var viewModel: AuthViewModel = buildAuthViewModel(repository)

    @Test
    fun `a letter typed in the email in the frame of the button is sent`() {
        open(email = "ana@example.co", password = PASSWORD)

        composeRule.inOneFrame(composeRule.emailField().typing("m"), submitButton().tapping())

        assertEquals(listOf(AskedSignIn(AuthMode.SignIn, EMAIL, PASSWORD)), repository.asked)
    }

    @Test
    fun `a letter typed in the password in the frame of the button is sent`() {
        open(email = EMAIL, password = "clave-segura-")

        composeRule.inOneFrame(composeRule.passwordField().typing("1"), submitButton().tapping())

        assertEquals(listOf(AskedSignIn(AuthMode.SignIn, EMAIL, PASSWORD)), repository.asked)
    }

    @Test
    fun `a letter typed in the frame of the done key is sent`() {
        open(email = EMAIL, password = "clave-segura-")

        composeRule.inOneFrame(
            composeRule.passwordField().typing("1"),
            composeRule.passwordField().pressingDone(),
        )

        assertEquals(listOf(AskedSignIn(AuthMode.SignIn, EMAIL, PASSWORD)), repository.asked)
    }

    @Test
    fun `an account is created with the letter typed in the frame of its button`() {
        open(email = EMAIL, password = "clave-segura-")
        changeMode()

        composeRule.inOneFrame(
            composeRule.passwordField().typing("1"),
            composeRule.onNodeWithText("Crear cuenta").tapping(),
        )

        assertEquals(listOf(AskedSignIn(AuthMode.SignUp, EMAIL, PASSWORD)), repository.asked)
    }

    @Test
    fun `an email brought back by undo is the one sent`() {
        open(email = EMAIL, password = PASSWORD)
        composeRule.emailField().performTextReplacement("beto@example.com")
        composeRule.waitForIdle()

        composeRule.undoTyping(composeRule.emailField())
        val shown: String = composeRule.emailField().heldText()
        submit()

        assertEquals(EMAIL, shown)
        assertEquals(shown, repository.asked.single().email)
    }

    @Test
    fun `a password brought back by undo is the one sent`() {
        open(email = EMAIL, password = PASSWORD)
        composeRule.passwordField().performTextReplacement("otra-clave-2")
        composeRule.waitForIdle()

        composeRule.undoTyping(composeRule.passwordField())
        val held: String = composeRule.passwordField().heldText()
        submit()

        assertEquals(PASSWORD, held)
        assertEquals(held, repository.asked.single().password)
    }

    @Test
    fun `an undo during a request that is refused is what the next try sends`() {
        open(email = EMAIL, password = PASSWORD)
        composeRule.passwordField().performTextReplacement("otra-clave-2")
        repository.answer = CompletableDeferred()
        submit()
        composeRule.undoTyping(composeRule.passwordField())

        repository.answer.complete(Unit)
        composeRule.waitForIdle()
        submit()

        assertEquals(listOf("otra-clave-2", PASSWORD), repository.asked.map { it.password })
    }

    @Test
    fun `what a password manager fills in the frame of the button is sent`() {
        open(email = "", password = "")

        composeRule.inOneFrame(
            composeRule.emailField().beingFilledWith(EMAIL),
            composeRule.passwordField().beingFilledWith(PASSWORD),
            submitButton().tapping(),
        )

        assertEquals(listOf(AskedSignIn(AuthMode.SignIn, EMAIL, PASSWORD)), repository.asked)
    }

    @Test
    fun `what a password manager fills reaches the copy`() {
        open(email = "", password = "")

        composeRule.inOneFrame(
            composeRule.emailField().beingFilledWith(EMAIL),
            composeRule.passwordField().beingFilledWith(PASSWORD),
        )

        assertEquals(EMAIL to PASSWORD, copy())
    }

    @Test
    fun `a double tap on the button sends one request`() {
        repository.answer = CompletableDeferred()
        open(email = EMAIL, password = PASSWORD)

        composeRule.inOneFrame(submitButton().tapping(), submitButton().tapping())

        assertEquals(1, repository.asked.size)
    }

    @Test
    fun `the button and the done key at once send one request`() {
        repository.answer = CompletableDeferred()
        open(email = EMAIL, password = PASSWORD)

        composeRule.inOneFrame(submitButton().tapping(), composeRule.passwordField().pressingDone())

        assertEquals(1, repository.asked.size)
    }

    @Test
    fun `an email refused in the frame of its last letter still says why`() {
        open(email = "an", password = PASSWORD)

        composeRule.inOneFrame(composeRule.emailField().typing("a"), submitButton().tapping())

        assertEquals(ValidationCode.EmailInvalid.toUserMessage(), errorOf(composeRule.emailField()))
    }

    @Test
    fun `a password refused in the frame of its last letter still says why`() {
        open(email = EMAIL, password = "cort")
        changeMode()

        composeRule.inOneFrame(
            composeRule.passwordField().typing("a"),
            composeRule.onNodeWithText("Crear cuenta").tapping(),
        )

        assertEquals(ValidationCode.PasswordTooShort.toUserMessage(), errorOf(composeRule.passwordField()))
    }

    @Test
    fun `a refusal leaves both fields as they were typed`() {
        open(email = EMAIL, password = PASSWORD)

        submit()

        composeRule.onNodeWithText("El correo o la contraseña no coinciden", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(EMAIL to PASSWORD, fields())
    }

    @Test
    fun `changing the mode keeps what is typed`() {
        open(email = EMAIL, password = PASSWORD)

        changeMode()

        assertEquals(EMAIL to PASSWORD, fields())
    }

    @Test
    fun `what came back after a recreation is sent as it is shown`() {
        open(email = EMAIL, password = PASSWORD)
        composeRule.emailField().performTextInputSelection(TextRange(1, 3))
        recreate()
        val held: Pair<String, String> = fields()
        assertEquals(TextRange(1, 3), composeRule.emailField().cursor())
        assertEquals(TextRange(PASSWORD.length), composeRule.passwordField().cursor())

        submit()

        assertEquals(EMAIL to PASSWORD, held)
        assertEquals(listOf(AskedSignIn(AuthMode.SignIn, held.first, held.second)), repository.asked)
    }

    @Test
    fun `what was typed dies with the process`() {
        open(email = EMAIL, password = PASSWORD)

        viewModel = buildAuthViewModel(repository)
        recreate()

        assertEquals("" to "", fields())
    }

    private fun fields(): Pair<String, String> =
        composeRule.emailField().heldText() to composeRule.passwordField().heldText()

    private fun copy(): Pair<String, String> {
        val form: AuthUiState.Form = viewModel.state.value as AuthUiState.Form
        return form.email to form.password
    }

    private fun errorOf(field: SemanticsNodeInteraction): String? {
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_THE_WAIT_TO_TELL_MS)
        return field.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Error)
    }

    private fun submitButton(): SemanticsNodeInteraction = composeRule.onNode(hasText("Entrar") and hasClickAction())

    private fun submit() {
        submitButton().performClick()
        composeRule.waitForIdle()
    }

    private fun changeMode() {
        composeRule.onNodeWithText("No tengo cuenta").performClick()
        composeRule.waitForIdle()
    }

    private fun open(email: String, password: String) {
        show()
        composeRule.emailField().performTextInput(email)
        composeRule.passwordField().performTextInput(password)
        composeRule.waitForIdle()
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        show()
    }

    private fun show() {
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity ->
            activity.setContent {
                EmmTheme { AuthScreen(onBack = {}, onOpenEmailApp = {}, vm = viewModel) }
            }
        }
        composeRule.waitForIdle()
    }
}
