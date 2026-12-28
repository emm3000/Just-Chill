package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupVerification
import com.emm.justchill.core.domain.shared.backup.BackupVerifier
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.feature.profile.ProfileMessage
import com.emm.justchill.feature.profile.toText
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private val UNRESTORABLE: String = ProfileMessage.BackupNotVerified(pairsInspected = 2).toText()

private class HeldBackupVerifier : BackupVerifier {

    private val outcome: CompletableDeferred<BackupVerification> = CompletableDeferred()

    fun findNothingRestorable() {
        outcome.complete(BackupVerification.NothingVerified(pairsInspected = 2))
    }

    override suspend fun verifyLatest(): BackupVerification = outcome.await()
}

@RunWith(RobolectricTestRunner::class)
class UnrestorableBackupMessageTest {

    private val backupController = FakeBackupController()
    private val verifier = HeldBackupVerifier()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<AuthRepository> { SignedInAuthRepository() }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
            factory<BackupController> { backupController }
            factory<BackupVerifier> { verifier }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `it is not read after the pad once a newer backup finished meanwhile`() {
        startAVerification()
        verifier.findNothingRestorable()
        composeRule.onNodeWithText(UNRESTORABLE).assertIsDisplayed()

        visitThePad { backupController.finishABackup() }

        composeRule.onNodeWithText(UNRESTORABLE).assertDoesNotExist()
    }

    @Test
    fun `it is still read after the pad when the session ended meanwhile, because no newer backup exists`() {
        startAVerification()
        verifier.findNothingRestorable()
        composeRule.onNodeWithText(UNRESTORABLE).assertIsDisplayed()

        visitThePad { backupController.forgetTheSession() }

        composeRule.onNodeWithText(UNRESTORABLE).assertIsDisplayed()
    }

    @Test
    fun `it is not repeated after the pad when a newer backup finished during the check`() {
        startAVerification()
        backupController.finishABackup()
        composeRule.waitForIdle()
        verifier.findNothingRestorable()
        composeRule.onNodeWithText(UNRESTORABLE).assertIsDisplayed()

        visitThePad()

        composeRule.onNodeWithText(UNRESTORABLE).assertDoesNotExist()
    }

    private fun startAVerification() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.tab("Más").performClick()
        composeRule.waitUntilMoreStopsMoving()
        composeRule.onNodeWithText("Copia en la nube").performScrollTo().performClick()
        composeRule.tapOnceDrawn(hasText("Verificar respaldo"))
        composeRule.waitForIdle()
    }

    private fun visitThePad(meanwhile: () -> Unit = {}) {
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.onNodeWithText(UNRESTORABLE).assertDoesNotExist()
        meanwhile()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()
    }
}
