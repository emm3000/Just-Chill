package com.emm.justchill.shell

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeCloudSnapshots
import kotlinx.coroutines.CompletableDeferred
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config

@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1600dp")
class ConsentReadWhileAPageOpensTest(private val gapMillis: Long, private val readEndsAfterMillis: Long) {

    private val account: FakeCloudSnapshots = FakeCloudSnapshots()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module {
            factory<AuthRepository> { SignedInAuthRepository() }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
            factory<CloudSnapshots> { account }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val reviewButton: SemanticsMatcher = control("Revisar")
    private val wayBack: SemanticsMatcher = hasContentDescription("Volver")

    @Before
    fun openAjustes() {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openAjustes()
        composeRule.waitUntilStill(reviewButton)
        account.listing = CompletableDeferred()
    }

    @Test
    fun `the consent whose copies are read as Categorias opens is not there on the way back`() {
        assertNoConsentOnTheWayBackFrom(control("Categorías"))
    }

    @Test
    fun `the consent whose copies are read as Copia en la nube opens is not there on the way back`() {
        assertNoConsentOnTheWayBackFrom(control("Copia en la nube"))
    }

    private fun assertNoConsentOnTheWayBackFrom(page: SemanticsMatcher) {
        composeRule.waitUntilStill(page)
        val reviewSpot: Offset = composeRule.spotOn(reviewButton)
        val pageSpot: Offset = composeRule.spotOn(page)
        composeRule.mainClock.autoAdvance = false
        composeRule.tapTheWindowOnTop(reviewSpot)
        composeRule.letTheHostWorkFor(gapMillis)
        composeRule.tapTheWindowOnTop(pageSpot)
        composeRule.letTheHostWorkFor(readEndsAfterMillis)
        account.listing.complete(Unit)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitUntilGone(page, from = wayBack)
        composeRule.waitForIdle()

        composeRule.onNode(wayBack).performClick()

        composeRule.assertNoSheetIsOpenOver(reviewButton)
    }

    companion object {

        @JvmStatic
        @Parameters(name = "{0} ms apart, read {1} ms later")
        fun gapsAndReads(): List<Array<Any>> = listOf(0L, 6L, 13L, 19L, 65L, 300L).flatMap { gapMillis: Long ->
            listOf(0L, 16L, 32L, 100L).map { readEndsAfterMillis: Long -> arrayOf<Any>(gapMillis, readEndsAfterMillis) }
        }
    }
}
