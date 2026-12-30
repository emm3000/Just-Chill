package com.emm.justchill.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val FAILURE: String = "No pudimos armar la tabla. Prueba otra vez."
private const val TABLE_ROW: String = "Tabla para Excel"
private const val FRAMES_INTO_THE_CLOSING: Int = 3

@RunWith(RobolectricTestRunner::class)
class ExportSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val failureInTheSheet: SemanticsMatcher = hasText(FAILURE) and hasAnyAncestor(isDialog())

    private var failure: CsvExportFailureUi? by mutableStateOf(null)
    private var isExporting: Boolean = false
    private var taps: List<String> = emptyList()
    private var dismissals: Int = 0

    @Test
    fun `a failure is drawn under the row of the table`() {
        renderSheet()

        fail()

        val message: Rect = failureBounds()
        assertTrue(message.top >= boundsOf(TABLE_ROW).bottom, "$message is not under its row")
    }

    @Test
    fun `a failure is announced as it arrives`() {
        val politeLiveRegion: SemanticsMatcher =
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        renderSheet()
        val regionsBeforeTheFailure: List<Int> =
            composeRule.onAllNodes(politeLiveRegion).fetchSemanticsNodes().map { node -> node.id }

        fail()

        val announced: Int = composeRule.onNode(politeLiveRegion and hasText(FAILURE)).fetchSemanticsNode().id
        assertTrue(announced in regionsBeforeTheFailure, "$announced arrived with its message")
    }

    @Test
    fun `a second failure is a new message to announce`() {
        val announcement: SemanticsMatcher =
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(FAILURE))
        renderSheet()

        val announcementsByMoment: List<Int> = listOf(
            { fail() },
            { tryAgain() },
            { fail() },
        ).map { moment: () -> Unit ->
            moment()
            composeRule.onAllNodes(announcement).fetchSemanticsNodes().size
        }

        assertEquals(listOf(1, 0, 1), announcementsByMoment)
    }

    @Test
    fun `each row does its own thing`() {
        renderSheet()

        composeRule.onNodeWithText("Copia completa").performClick()
        composeRule.onNodeWithText(TABLE_ROW).performClick()

        assertEquals(listOf("copy", "table"), taps)
    }

    @Test
    fun `no row answers while a file is being made`() {
        isExporting = true
        renderSheet()

        composeRule.onNodeWithText("Copia completa").assertHasNoClickAction()
        composeRule.onNodeWithText(TABLE_ROW).assertHasNoClickAction()
    }

    @Test
    fun `a sheet that is closing leaves the failure to the page`() {
        renderSheet()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
            .performSemanticsAction(SemanticsActions.Dismiss)
        repeat(FRAMES_INTO_THE_CLOSING) { composeRule.mainClock.advanceTimeByFrame() }
        assertEquals(0, dismissals)

        failure = CsvExportFailureUi(isShown = false)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(1, dismissals)
        assertEquals(false, failure?.isShown)
    }

    private fun fail() {
        failure = CsvExportFailureUi(isShown = false)
        composeRule.waitForIdle()
    }

    private fun tryAgain() {
        failure = null
        composeRule.waitForIdle()
    }

    private fun failureBounds(): Rect = composeRule.onNode(failureInTheSheet, useUnmergedTree = true)
        .assertIsDisplayed()
        .fetchSemanticsNode().boundsInRoot

    private fun boundsOf(row: String): Rect = composeRule.onNodeWithText(row).fetchSemanticsNode().boundsInRoot

    private fun renderSheet() {
        composeRule.setContent {
            EmmTheme {
                ExportSheet(
                    isExporting = isExporting,
                    csvFailure = failure,
                    actions = ExportActions(
                        onCopy = { taps += "copy" },
                        onCsv = { taps += "table" },
                        onCsvFailureShow = { failure = failure?.copy(isShown = true) },
                    ),
                    onDismiss = { dismissals++ },
                )
            }
        }
        composeRule.waitForIdle()
    }
}
