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
        composeRule.assertOneBackReturnsTo(hasContentDescription("Buscar") and !hasSetTextAction(), ledgerIo)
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
    fun `Repartir tapped twice leaves one page to go back from`() {
        val split: SemanticsMatcher = hasText("Repartir") and hasClickAction()
        composeRule.openFromInicio("Menú")
        composeRule.waitUntilDrawn(split)
        composeRule.onNode(split).performScrollTo()

        composeRule.assertOneBackReturnsTo(split, ledgerIo)
    }
}
