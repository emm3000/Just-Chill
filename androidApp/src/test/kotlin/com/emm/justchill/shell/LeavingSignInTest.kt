package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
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
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.testing.FakeBackupAvailability
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SIGN_IN_PAGE: String = "Entra a tu cuenta"

@RunWith(RobolectricTestRunner::class)
class LeavingSignInTest {

    private val repository = HeldSignInRepository()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<AuthRepository> { repository }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `leaving while the request runs closes sign-in`() {
        submitSignIn()

        leave()

        composeRule.onNodeWithText(SIGN_IN_PAGE).assertDoesNotExist()
    }

    @Test
    fun `a sign-in left while its request runs never signs in later`() {
        submitSignIn()
        leave()

        repository.answerSignIn()
        composeRule.waitForIdle()

        assertEquals<SessionStatus>(SessionStatus.NotAuthenticated, repository.sessionStatus.value)
    }

    private fun submitSignIn() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.tab("Más").performClick()
        composeRule.onNode(hasText("Copia en la nube") and hasClickAction()).performScrollTo().performClick()
        composeRule.onNodeWithText(SIGN_IN_PAGE).assertIsDisplayed()
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("ana@example.com")
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput("clave-segura-1")
        composeRule.onNode(hasText("Entrar") and hasClickAction()).performClick()
        composeRule.onNodeWithText("Entrando…").assertIsDisplayed()
        assertTrue(repository.isSignInAsked)
    }

    private fun leave() {
        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.waitForIdle()
    }
}
