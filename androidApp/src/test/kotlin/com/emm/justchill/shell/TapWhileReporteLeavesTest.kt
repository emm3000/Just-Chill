package com.emm.justchill.shell

import android.content.Intent
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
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

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val phone: PausableHost = PausableHost()
    private val categoryRow: SemanticsMatcher = hasClickAction() and isRowOf("Sin categoría")
    private val movementRow: SemanticsMatcher = hasClickAction() and isRowOf("Menú") and !hasSetTextAction()
    private val shareButton: SemanticsMatcher = hasContentDescription("Compartir el resumen")

    @Before
    fun openReporte() {
        host.saveASpend()
        composeRule.runOnUiThread(phone::resume)
        composeRule.setContent { phone.Content(host.app) }
        composeRule.tab("Reporte").performClick()
        composeRule.waitUntilDrawn(categoryRow)
        composeRule.onNode(categoryRow).performScrollTo()
        composeRule.waitForIdle()
    }

    @Test
    fun `a category tapped twice leaves one page to go back from`() {
        assertOneBackReturnsTo(categoryRow)
    }

    @Test
    fun `a movement tapped twice on the page of a category leaves one page to go back from`() {
        composeRule.onNode(categoryRow).performClick()
        composeRule.waitUntilDrawn(movementRow)
        composeRule.onNode(movementRow).performScrollTo()

        assertOneBackReturnsTo(movementRow)
    }

    @Test
    fun `a share tapped while a category opens never opens on the way back`() {
        tapInARow(categoryRow, shareButton)

        goBack()

        composeRule.onNode(shareButton).assertIsDisplayed()
        assertEquals(emptyList(), takeOpenedScreens())
    }

    @Test
    fun `a share tapped twice opens one share sheet`() {
        composeRule.tapTwiceAcrossAPause(phone, shareButton)

        assertEquals(listOf<String?>(Intent.ACTION_CHOOSER), takeOpenedScreens())
    }

    private fun assertOneBackReturnsTo(row: SemanticsMatcher) {
        listOf(16L, DOUBLE_TAP_GAP_MILLIS).forEach { gapMillis: Long ->
            composeRule.waitForIdle()
            tapInARow(row, row, gapMillis)

            goBack()

            composeRule.onNode(row).assertIsDisplayed()
        }
    }

    private fun tapInARow(first: SemanticsMatcher, second: SemanticsMatcher, gapMillis: Long = DOUBLE_TAP_GAP_MILLIS) {
        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(first).performClick()
        composeRule.mainClock.advanceTimeBy(gapMillis)
        composeRule.onNode(second).performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNode(first).assertDoesNotExist()
    }

    private fun goBack() {
        composeRule.onNode(hasContentDescription("Volver")).performClick()
        composeRule.waitForIdle()
    }

    private fun isRowOf(name: String): SemanticsMatcher =
        hasText(name, substring = true) or hasContentDescription(name, substring = true)
}
