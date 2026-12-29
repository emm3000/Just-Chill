package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class TapWhileCategoriasLeavesTest {

    private val ledgerIo: HoldableIo = HoldableIo()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(overrides = ledgerOver(ledgerIo))

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val categoryRow: SemanticsMatcher = hasText("Comida") and hasClickAction() and !hasSetTextAction()
    private val newCategoryChip: SemanticsMatcher = hasContentDescription("Nueva categoría")

    @Before
    fun openCategorias() {
        host.saveOneOfEach()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openCategorias()
        composeRule.waitUntilDrawn(categoryRow)
    }

    @Test
    fun `a category tapped twice leaves one page to go back from`() {
        composeRule.assertOneBackReturnsTo(categoryRow, ledgerIo)
    }

    @Test
    fun `Nueva tapped twice leaves one page to go back from`() {
        composeRule.assertOneBackReturnsTo(newCategoryChip, ledgerIo)
    }

    @Test
    fun `Nueva tapped while a category opens never opens on the way back`() {
        composeRule.tapInARow(categoryRow, newCategoryChip, ledgerIo)

        composeRule.goBackTo(categoryRow)
    }
}
