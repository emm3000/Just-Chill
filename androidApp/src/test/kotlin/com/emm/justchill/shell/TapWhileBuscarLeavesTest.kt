package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class TapWhileBuscarLeavesTest {

    private val ledgerIo: HoldableIo = HoldableIo()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(overrides = ledgerOver(ledgerIo))

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val foundMovement: SemanticsMatcher = movementRow("Menú") and hasContentDescription("Gasto S/\u00A018.00")

    @Before
    fun findAMovement() {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.onNode(hasContentDescription("Buscar")).performClick()
        composeRule.waitUntilDrawn(hasSetTextAction())
        composeRule.onNode(hasSetTextAction()).performTextInput("Menú")
        composeRule.waitUntilDrawn(foundMovement)
    }

    @Test
    fun `a movement tapped twice leaves one page to go back from`() {
        composeRule.assertOneBackReturnsTo(foundMovement, ledgerIo)
    }

    @Test
    fun `the categories tapped while a movement opens are closed on the way back`() {
        assertNoSheetIsOpenAfterTapping(hasContentDescription("Categoría"))
    }

    @Test
    fun `the amounts tapped while a movement opens are closed on the way back`() {
        assertNoSheetIsOpenAfterTapping(hasContentDescription("Monto"))
    }

    private fun assertNoSheetIsOpenAfterTapping(chip: SemanticsMatcher) {
        composeRule.tapInARow(foundMovement, chip, ledgerIo)

        composeRule.goBackTo(foundMovement)

        composeRule.onAllNodes(isRoot()).assertCountEquals(1)
    }
}
