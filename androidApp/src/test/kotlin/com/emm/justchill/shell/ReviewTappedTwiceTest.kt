package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.cloudSnapshotTakenAt
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class ReviewTappedTwiceTest {

    private val ledgerIo: HoldableIo = HoldableIo()
    private val yesterday: LocalDateTime = LocalDateTime(2026, Month.AUGUST, 14, 21, 40)

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module {
            includes(ledgerOver(ledgerIo))
            factory<AuthRepository> { SignedInAuthRepository() }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
            factory<CloudSnapshots> { FakeCloudSnapshots(listOf(cloudSnapshotTakenAt(yesterday))) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val reviewButton: SemanticsMatcher = hasText("Revisar") and hasClickAction()

    @Before
    fun openAjustes() {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openAjustes()
        composeRule.waitUntilDrawn(reviewButton)
    }

    @Test
    fun `Revisar tapped twice in Ajustes leaves one list of copies to go back from`() {
        composeRule.assertOneBackReturnsTo(reviewButton, ledgerIo)
    }

    @Test
    fun `Revisar tapped twice in Copia en la nube leaves one list of copies to go back from`() {
        val rowOfAjustes: SemanticsMatcher = hasText("Copia en la nube") and hasClickAction()
        composeRule.onNode(rowOfAjustes).performScrollTo().performClick()
        composeRule.waitUntilGone(rowOfAjustes, from = reviewButton)

        composeRule.assertOneBackReturnsTo(reviewButton, ledgerIo)
    }
}
