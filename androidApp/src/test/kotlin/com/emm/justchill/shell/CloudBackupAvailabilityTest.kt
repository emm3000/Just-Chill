package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.testing.FakeBackupAvailability
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val PRIVACY_ROW: String = "Tu plata vive en tu teléfono"

private val CLOUD_TEXTS: List<SemanticsMatcher> =
    listOf("nube", "tu cuenta", "ana@example.com")
        .map { text: String -> hasText(text, substring = true, ignoreCase = true) }

private val SESSION_TEXT: SemanticsMatcher = hasText("sesión", substring = true, ignoreCase = true)

private val ACCOUNT_NOTE: SemanticsMatcher = hasText("Si entras con tu cuenta")

@RunWith(RobolectricTestRunner::class)
class CloudBackupAvailabilityTest {

    private var availability: BackupAvailability = FakeBackupAvailability(isAvailable = false)
    private var authRepository: AuthRepository = HeldSignInRepository()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<BackupAvailability> { availability }
            factory<AuthRepository> { authRepository }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `Más offers the cloud copy while it is available`() {
        availability = FakeBackupAvailability(isAvailable = true)
        authRepository = SignedInAuthRepository()

        openMore()

        for (cloudText: SemanticsMatcher in CLOUD_TEXTS) {
            composeRule.onAllNodes(cloudText).onFirst().assertExists()
        }
    }

    @Test
    fun `Más never mentions the cloud copy while it is off, even signed in`() {
        authRepository = SignedInAuthRepository()

        openMore()

        for (cloudText: SemanticsMatcher in CLOUD_TEXTS + SESSION_TEXT) {
            composeRule.onAllNodes(cloudText).assertCountEquals(0)
        }
    }

    @Test
    fun `Privacidad says what an account sends while the cloud copy is available`() {
        availability = FakeBackupAvailability(isAvailable = true)

        openPrivacy()

        composeRule.onAllNodes(ACCOUNT_NOTE).assertCountEquals(1)
    }

    @Test
    fun `Privacidad speaks of no account while the cloud copy is off`() {
        openPrivacy()

        composeRule.onAllNodes(hasText("cuenta", substring = true, ignoreCase = true)).assertCountEquals(0)
    }

    @Test
    fun `the bar asks for the pending disclosure while the cloud copy is available`() {
        availability = FakeBackupAvailability(isAvailable = true)
        authRepository = SignedInAuthRepository()

        openApp()

        composeRule.tab("Más, requiere tu atención").assertIsDisplayed()
    }

    @Test
    fun `the bar asks for no attention while the cloud copy is off`() {
        authRepository = SignedInAuthRepository()

        openApp()

        composeRule.tab("Más").assertIsDisplayed()
    }

    private fun openMore() {
        openApp()
        composeRule.onNode(hasContentDescription("Más", substring = true) and isSelectable()).performClick()
        composeRule.waitUntilDrawn(hasText(PRIVACY_ROW))
    }

    private fun openPrivacy() {
        openMore()
        composeRule.onNode(hasText(PRIVACY_ROW)).performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasText("Leer la política completa"))
    }

    private fun openApp() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitForIdle()
    }
}
