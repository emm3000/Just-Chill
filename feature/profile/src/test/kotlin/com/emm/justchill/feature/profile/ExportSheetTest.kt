package com.emm.justchill.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.emm.justchill.core.domain.transaction.TransactionsCsvScope
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private const val FAILURE: String = "No pude exportar tus movimientos. Inténtalo de nuevo."
private const val MONTH_ROW: String = "Movimientos de este mes"
private const val EVERYTHING_ROW: String = "Todos los movimientos"
private const val FRAMES_INTO_THE_CLOSING: Int = 3

@RunWith(RobolectricTestRunner::class)
class ExportSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val failureInTheSheet: SemanticsMatcher = hasText(FAILURE) and hasAnyAncestor(isDialog())

    private var failure: CsvExportFailureUi? by mutableStateOf(null)
    private var dismissals: Int = 0

    @Test
    fun `a failure of the month is drawn between its row and the next`() {
        renderSheet()

        failWith(TransactionsCsvScope.CurrentMonth)

        val message: Rect = failureBounds()
        assertTrue(message.top >= boundsOf(MONTH_ROW).bottom, "$message is not under its row")
        assertTrue(message.bottom <= boundsOf(EVERYTHING_ROW).top, "$message is not over the next row")
    }

    @Test
    fun `a failure of the whole history is drawn under its row`() {
        renderSheet()

        failWith(TransactionsCsvScope.Everything)

        val message: Rect = failureBounds()
        assertTrue(message.top >= boundsOf(EVERYTHING_ROW).bottom, "$message is not under its row")
    }

    @Test
    fun `a failure is announced as it arrives`() {
        val politeLiveRegion: SemanticsMatcher =
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        renderSheet()
        val regionsBeforeTheFailure: List<Int> =
            composeRule.onAllNodes(politeLiveRegion).fetchSemanticsNodes().map { node -> node.id }

        failWith(TransactionsCsvScope.CurrentMonth)

        val announced: Int = composeRule.onNode(politeLiveRegion and hasText(FAILURE)).fetchSemanticsNode().id
        assertTrue(announced in regionsBeforeTheFailure, "$announced arrived with its message")
    }

    @Test
    fun `a second failure is a new message to announce`() {
        renderSheet()
        failWith(TransactionsCsvScope.Everything)
        val first: Int = composeRule.onNode(failureInTheSheet, useUnmergedTree = true).fetchSemanticsNode().id

        failWith(TransactionsCsvScope.Everything)

        val second: Int = composeRule.onNode(failureInTheSheet, useUnmergedTree = true).fetchSemanticsNode().id
        assertNotEquals(first, second)
    }

    @Test
    fun `a sheet that is closing leaves the failure to the page`() {
        renderSheet()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
            .performSemanticsAction(SemanticsActions.Dismiss)
        repeat(FRAMES_INTO_THE_CLOSING) { composeRule.mainClock.advanceTimeByFrame() }
        assertEquals(0, dismissals)

        failure = CsvExportFailureUi(TransactionsCsvScope.Everything, isShown = false)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(1, dismissals)
        assertEquals(false, failure?.isShown)
    }

    private fun failWith(scope: TransactionsCsvScope) {
        failure = CsvExportFailureUi(scope, isShown = false)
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
                    op = ProfileOp.None,
                    csvFailure = failure,
                    actions = ExportActions(
                        onOpen = {},
                        onBackup = {},
                        onCsv = {},
                        onCsvFailureShown = { failure = failure?.copy(isShown = true) },
                    ),
                    onDismiss = { dismissals++ },
                )
            }
        }
        composeRule.waitForIdle()
    }
}
