package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollTo
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class TapWhileAjustesLeavesTest {

    private val ledgerIo: HoldableIo = HoldableIo()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(overrides = ledgerOver(ledgerIo))

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Before
    fun openAjustes() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openAjustes()
    }

    @Test
    fun `the limit tapped twice leaves one page to go back from`() {
        assertOneBackReturnsToTheRow("Límite del mes")
    }

    @Test
    fun `Categorías tapped twice leaves one page to go back from`() {
        assertOneBackReturnsToTheRow("Categorías")
    }

    @Test
    fun `Con qué pagas tapped twice leaves one page to go back from`() {
        assertOneBackReturnsToTheRow("Con qué pagas")
    }

    @Test
    fun `Copia en Google Drive tapped twice leaves one page to go back from`() {
        assertOneBackReturnsToTheRow("Copia en Google Drive")
    }

    @Test
    fun `Traer una copia tapped twice leaves one page to go back from`() {
        assertOneBackReturnsToTheRow("Traer una copia")
    }

    @Test
    fun `Privacidad tapped twice leaves one page to go back from`() {
        assertOneBackReturnsToTheRow("Privacidad")
    }

    private fun assertOneBackReturnsToTheRow(title: String) {
        composeRule.waitUntilDrawn(row(title))
        composeRule.onNode(row(title)).performScrollTo()

        composeRule.assertOneBackReturnsTo(row(title), ledgerIo)
    }

    private fun row(title: String): SemanticsMatcher = hasText(title) and hasClickAction()
}
