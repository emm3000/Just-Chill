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
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeCloudSnapshots
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val CONSENT: String = "Tu copia va a llevar todo"

@RunWith(RobolectricTestRunner::class)
class ConsentAfterSignInTest {

    private val repository = HeldSignInRepository()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<AuthRepository> { repository }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
            factory<CloudSnapshots> { FakeCloudSnapshots() }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `not now at the last step of signing in leaves the consent in Ajustes`() {
        openSignIn()
        signIn()

        composeRule.waitUntilDrawn(hasText(CONSENT))
        composeRule.onNodeWithText("Ahora no").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(CONSENT).assertDoesNotExist()
        composeRule.onNode(hasText("Revisar") and hasClickAction()).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `coming back from sign-in with no session asks for no consent`() {
        openSignIn()

        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Copia en la nube").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(CONSENT).assertDoesNotExist()
    }

    private fun openSignIn() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.tab("Más").performClick()
        composeRule.onNode(hasText("Copia en la nube") and hasClickAction()).performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasText("Entra a tu cuenta"))
    }

    private fun signIn() {
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("ana@example.com")
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput("clave-segura-1")
        repository.answerSignIn()
        composeRule.onNode(hasText("Entrar") and hasClickAction()).performClick()
    }
}
