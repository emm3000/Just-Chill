package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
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
class TapWhileInicioLeavesTest {

    private val ledgerIo: HoldableIo = HoldableIo()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(overrides = ledgerOver(ledgerIo))

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val movement: SemanticsMatcher = movementRow("Menú") and !hasText("Nota")
    private val searchButton: SemanticsMatcher = hasContentDescription("Buscar") and !hasSetTextAction()
    private val monthTitle: SemanticsMatcher = hasText("Agosto") and hasClickAction()
    private val limitOffer: SemanticsMatcher = hasText("Poner un límite") and hasClickAction()

    @Before
    fun openInicio() {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitUntilOnInicio(movement)
    }

    @Test
    fun `a movement tapped twice leaves one page to go back from`() {
        composeRule.assertOneBackReturnsTo(movement, ledgerIo)
    }

    @Test
    fun `Buscar tapped twice leaves one page to go back from`() {
        composeRule.assertOneBackReturnsTo(searchButton, ledgerIo)
    }

    @Test
    fun `Ajustes tapped twice leaves one page to go back from`() {
        composeRule.assertOneBackReturnsTo(hasContentDescription("Ajustes"), ledgerIo)
    }

    @Test
    fun `the offer of a limit tapped twice leaves one page to go back from`() {
        composeRule.waitUntilOnInicio(limitOffer)

        composeRule.assertOneBackReturnsTo(limitOffer, ledgerIo)
    }

    @Test
    fun `the months tapped while Buscar opens are closed on the way back`() {
        composeRule.assertNoSheetIsLeftOpen(searchButton, monthTitle, ledgerIo)
    }

    @Test
    fun `the months tapped while Ajustes opens are closed on the way back`() {
        composeRule.assertNoSheetIsLeftOpen(hasContentDescription("Ajustes"), monthTitle, ledgerIo)
    }

    @Test
    fun `the months tapped while a movement opens are closed on the way back`() {
        composeRule.assertNoSheetIsLeftOpen(movement, monthTitle, ledgerIo)
    }
}
