package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class TapWhileLeavingTest {

    private val ledgerIo: HoldableIo = HoldableIo()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(overrides = ledgerOver(ledgerIo))

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val rowOfAna: SemanticsMatcher = hasContentDescription("te debe", substring = true)
    private val paymentButton: SemanticsMatcher = hasText("Me pagó")
    private val rowOfTheLoan: SemanticsMatcher = hasText("Pasajes") and hasClickAction() and !hasText("Nota")

    @Test
    fun `a payment button tapped twice leaves one page to go back from`() {
        openDeudasWithALoan()
        composeRule.tapOnceDrawn(rowOfAna)

        composeRule.assertOneBackReturnsTo(paymentButton, ledgerIo, wayBack = "Cerrar")
    }

    @Test
    fun `a loan tapped twice on the page of a person leaves one page to go back from`() {
        openDeudasWithALoan()
        composeRule.tapOnceDrawn(rowOfAna)

        composeRule.assertOneBackReturnsTo(rowOfTheLoan, ledgerIo)
    }

    @Test
    fun `a person tapped twice in Deudas leaves one page to go back from`() {
        openDeudasWithALoan()

        composeRule.assertOneBackReturnsTo(rowOfAna, ledgerIo)
    }

    @Test
    fun `the button that notes a debt tapped twice leaves one page to go back from`() {
        openDeudasWithALoan()

        composeRule.assertOneBackReturnsTo(hasContentDescription("Anotar una deuda"), ledgerIo, wayBack = "Cerrar")
    }

    @Test
    fun `the request for money tapped while a debt opens is closed on the way back`() {
        openDeudasWithALoan()
        composeRule.tapOnceDrawn(rowOfAna)
        composeRule.waitUntilDrawn(rowOfTheLoan)

        composeRule.tapInARow(rowOfTheLoan, hasText("Pedirle la plata"), ledgerIo)
        composeRule.goBackTo(rowOfTheLoan)

        composeRule.onAllNodes(isRoot()).assertCountEquals(1)
    }

    private fun openDeudasWithALoan() {
        host.saveOneOfEach()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openDeudas()
    }
}
