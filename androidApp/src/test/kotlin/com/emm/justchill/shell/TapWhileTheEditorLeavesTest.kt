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
class TapWhileTheEditorLeavesTest {

    private val ledgerIo: HoldableIo = HoldableIo()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(overrides = ledgerOver(ledgerIo))

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val splitButton: SemanticsMatcher = hasText("Repartir") and hasClickAction()

    @Before
    fun openTheMovement() {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openFromInicio("Menú")
        composeRule.waitUntilDrawn(splitButton)
        composeRule.onNode(splitButton).performScrollTo()
    }

    @Test
    fun `Repartir tapped twice leaves one page to go back from`() {
        composeRule.assertOneBackReturnsTo(splitButton, ledgerIo)
    }

    @Test
    fun `the amount tapped while the split opens is closed on the way back`() {
        assertNoSheetIsOpenAfterTapping("S/\u00A018.00")
    }

    @Test
    fun `the categories tapped while the split opens are closed on the way back`() {
        assertNoSheetIsOpenAfterTapping("En qué")
    }

    @Test
    fun `the accounts tapped while the split opens are closed on the way back`() {
        assertNoSheetIsOpenAfterTapping("Con qué")
    }

    @Test
    fun `the days tapped while the split opens are closed on the way back`() {
        assertNoSheetIsOpenAfterTapping("Cuándo")
    }

    @Test
    fun `the note tapped while the split opens is closed on the way back`() {
        assertNoSheetIsOpenAfterTapping("Nota")
    }

    private fun assertNoSheetIsOpenAfterTapping(row: String) {
        composeRule.assertNoSheetIsLeftOpen(splitButton, hasText(row) and hasClickAction(), ledgerIo)
    }
}
