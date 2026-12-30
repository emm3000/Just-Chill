package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupController
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.testing.FakeBackupAvailability
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class TapOnACloudPageStillArrivingTest {

    private val failedCopy = BackupHealth(
        mark = null,
        consecutiveFailures = 1,
        lastFailureReason = BackupFailureReason.Network,
        canUploadToDestination = true,
        isAwaitingCopyDecision = false,
    )
    private val controller: BackupController = mockk(relaxed = true) {
        every { isBackingUp } returns MutableStateFlow(false)
        every { health } returns MutableStateFlow(failedCopy)
    }

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module {
            includes(ledgerOver(Dispatchers.Unconfined))
            factory<AuthRepository> { SignedInAuthRepository() }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
            factory<BackupController> { controller }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val notice: SemanticsMatcher = hasText("Ver tu copia en la nube") and hasClickAction()
    private val tryAgain: SemanticsMatcher = hasText("Reintentar") and hasClickAction()

    @Test
    fun `the second tap of a double tap on the notice makes no copy`() {
        openAjustes()
        composeRule.mainClock.autoAdvance = false

        composeRule.onNode(notice).performTouchInput { click() }
        composeRule.letTheHostWorkFor(DOUBLE_TAP_GAP_MILLIS)
        composeRule.onNode(tryAgain).performTouchInput { click() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        verify(exactly = 0) { controller.requestBackup(any()) }
    }

    @Test
    fun `once the page has arrived its button makes the copy`() {
        openAjustes()

        composeRule.onNode(notice).performClick()
        composeRule.waitUntilGone(notice, from = tryAgain)
        composeRule.waitForIdle()
        composeRule.onNode(tryAgain).performClick()

        verify(exactly = 1) { controller.requestBackup(manual = true) }
    }

    private fun openAjustes() {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openAjustes()
        composeRule.waitUntilDrawn(notice)
        composeRule.waitForIdle()
    }
}
