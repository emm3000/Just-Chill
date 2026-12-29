package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTouchInput
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class EditorClosedWithItsSheetTappedTest {

    private val ledgerIo: HoldableIo = HoldableIo()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(overrides = ledgerOver(ledgerIo))

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val dayRow: SemanticsMatcher = hasText("Cuándo") and hasClickAction()

    @Before
    fun openTheApp() {
        host.saveOneOfEach()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
    }

    @Test
    fun `the days tapped while a movement closes are gone with it`() {
        assertTheSheetGoesWithTheEditor { composeRule.openFromInicio("Menú") }
    }

    @Test
    fun `the days tapped while a debt closes are gone with it`() {
        assertTheSheetGoesWithTheEditor { composeRule.openTheDebt() }
    }

    @Test
    fun `the days tapped while a payment closes are gone with it`() {
        assertTheSheetGoesWithTheEditor { composeRule.openThePayment() }
    }

    private fun assertTheSheetGoesWithTheEditor(openTheEditor: () -> Unit) {
        openTheEditor()
        composeRule.waitUntilDrawn(dayRow)
        composeRule.waitForIdle()

        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(hasContentDescription("Volver")).performTouchInput { click() }
        composeRule.letTheHostWorkFor(16L)
        composeRule.onNode(dayRow).performTouchInput { click() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitUntil(HOST_WAIT_MILLIS) { composeRule.onAllNodes(dayRow).fetchSemanticsNodes().isEmpty() }
        composeRule.waitForIdle()

        composeRule.onAllNodes(isRoot()).assertCountEquals(1)
    }
}
