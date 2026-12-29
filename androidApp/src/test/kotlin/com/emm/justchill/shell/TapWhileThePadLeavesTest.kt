package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class TapWhileThePadLeavesTest {

    private val ledgerIo: HoldableIo = HoldableIo()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(overrides = ledgerOver(ledgerIo))

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val newAccount: SemanticsMatcher = hasText("Crear cuenta") and hasClickAction()

    @Before
    fun openThePadWithNoAccount() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.onNode(hasContentDescription("Anotar movimiento")).performClick()
        composeRule.waitUntilDrawn(newAccount)
    }

    @Test
    fun `the days tapped while the accounts open are closed on the way back`() {
        composeRule.assertNoSheetIsLeftOpen(newAccount, hasContentDescription("Cuándo", substring = true), ledgerIo)
    }

    @Test
    fun `the note tapped while the accounts open is closed on the way back`() {
        composeRule.assertNoSheetIsLeftOpen(newAccount, hasContentDescription("Agregar una nota"), ledgerIo)
    }
}
