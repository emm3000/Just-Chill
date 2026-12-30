package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeCloudSnapshots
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
class NoticeTappedWhileAjustesLeavesTest(private val page: String) {

    private val ledgerIo: HoldableIo = HoldableIo()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module {
            includes(ledgerOver(ledgerIo))
            factory<AuthRepository> { SignedInAuthRepository() }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
            factory<CloudSnapshots> { FakeCloudSnapshots() }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val notice: SemanticsMatcher = row("Ver tu copia en la nube")

    @Before
    fun openAjustes() {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openAjustes()
        composeRule.waitUntilDrawn(notice)
        composeRule.waitUntilDrawn(row(page))
    }

    @Test
    fun `the notice tapped while a page opens leaves one page to go back from`() {
        composeRule.tapInARow(row(page), notice, ledgerIo, gapMillis = 16L)

        composeRule.goBackTo(row(page))
    }

    private fun row(title: String): SemanticsMatcher = hasText(title) and hasClickAction()

    companion object {

        @JvmStatic
        @Parameters(name = "{0}")
        fun pages(): List<String> = listOf("Categorías", "Copia en la nube", "ana@example.com")
    }
}
