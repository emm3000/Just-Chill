package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.feature.profile.LOCAL_ONLY_SENTENCE
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val SIGNED_OUT_PRIVACY: String = "100 % local, sin cuenta"

private val CLOUD_TEXTS: List<SemanticsMatcher> =
    listOf("sesión", "Respaldar ahora", "Verificar respaldo", "nube")
        .map { text: String -> hasText(text, substring = true, ignoreCase = true) }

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

        openMoreSignedOut()

        for (cloudText: SemanticsMatcher in CLOUD_TEXTS) {
            composeRule.onAllNodes(cloudText).onFirst().assertExists()
        }
    }

    @Test
    fun `Más never mentions the cloud copy while it is off`() {
        openMoreSignedOut()

        for (cloudText: SemanticsMatcher in CLOUD_TEXTS) {
            composeRule.onAllNodes(cloudText).assertCountEquals(0)
        }
    }

    @Test
    fun `Más says that the data stays on the phone while the cloud copy is off`() {
        openMoreSignedOut()

        composeRule.onNodeWithText(LOCAL_ONLY_SENTENCE).assertIsDisplayed()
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

    private fun openMoreSignedOut() {
        openApp()
        composeRule.tab("Más").performClick()
        composeRule.waitUntilDrawn(hasText(SIGNED_OUT_PRIVACY))
    }

    private fun openApp() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitForIdle()
    }
}
