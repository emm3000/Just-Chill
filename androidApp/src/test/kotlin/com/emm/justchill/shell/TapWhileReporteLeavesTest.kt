package com.emm.justchill.shell

import android.content.Intent
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class TapWhileReporteLeavesTest {

    private val ledgerIo: HoldableIo = HoldableIo()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(overrides = ledgerOver(ledgerIo))

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val phone: PausableHost = PausableHost()
    private val categoryRow: SemanticsMatcher = hasClickAction() and isRowOf("Sin categoría")
    private val movementRow: SemanticsMatcher = hasClickAction() and isRowOf("Menú") and !hasText("Nota")
    private val shareButton: SemanticsMatcher = hasContentDescription("Compartir el resumen")
    private val monthTitle: SemanticsMatcher = hasText("Agosto", substring = true) and hasClickAction()

    @Before
    fun openReporte() {
        host.saveASpend()
        composeRule.openTheAppOn(phone, host.app)
        composeRule.tab("Resumen").performClick()
        composeRule.waitUntilDrawn(categoryRow)
        composeRule.onNode(categoryRow).performScrollTo()
        composeRule.waitForIdle()
    }

    @Test
    fun `a category tapped twice leaves one page to go back from`() {
        composeRule.assertOneBackReturnsTo(categoryRow, ledgerIo)
    }

    @Test
    fun `a movement tapped twice on the page of a category leaves one page to go back from`() {
        composeRule.onNode(categoryRow).performClick()
        composeRule.waitUntilDrawn(movementRow)
        composeRule.onNode(movementRow).performScrollTo()

        composeRule.assertOneBackReturnsTo(movementRow, ledgerIo)
    }

    @Test
    fun `a share tapped while a category opens never opens on the way back`() {
        composeRule.tapInARow(categoryRow, shareButton, ledgerIo)

        composeRule.goBackTo(shareButton)

        assertEquals(emptyList(), takeOpenedScreens())
    }

    @Test
    fun `the months tapped while a category opens are closed on the way back`() {
        composeRule.assertNoSheetIsLeftOpen(categoryRow, monthTitle, ledgerIo)
    }

    @Test
    fun `the months still being read when a category opens are closed on the way back`() {
        composeRule.tapInARow(monthTitle, categoryRow, ledgerIo)

        composeRule.goBackTo(categoryRow)

        composeRule.onAllNodes(isRoot()).assertCountEquals(1)
    }

    @Test
    fun `a share tapped twice opens one share sheet`() {
        composeRule.tapTwiceAcrossAPause(phone, shareButton)

        assertEquals(listOf<String?>(Intent.ACTION_CHOOSER), takeOpenedScreens())
    }

    private fun isRowOf(name: String): SemanticsMatcher =
        hasText(name, substring = true) or hasContentDescription(name, substring = true)
}
