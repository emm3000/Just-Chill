package com.emm.justchill.feature.transaction.capture

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SPOKEN_LINE: String = "Gastado en agosto: S/\u00A00.00. Toca para ver tus movimientos."

@RunWith(RobolectricTestRunner::class)
class MonthSpendLineTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a tap on the month total opens the movements once`() {
        var opened = 0

        showPad(onOpenTransactions = { opened += 1 })

        composeRule
            .onNodeWithContentDescription(SPOKEN_LINE)
            .performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `the month line gives TalkBack its words once`() {
        showPad()

        val spokenApart: List<String> = listOf("Gastado en agosto", "S/\u00A00.00").filter { text: String ->
            composeRule.onNodeWithText(text, useUnmergedTree = true).isGivenToTalkBack()
        }

        assertTrue(composeRule.onNodeWithContentDescription(SPOKEN_LINE).isGivenToTalkBack())
        assertEquals(emptyList(), spokenApart)
    }

    private fun SemanticsNodeInteraction.isGivenToTalkBack(): Boolean {
        val node: SemanticsNode = fetchSemanticsNode()
        val host: View = (node.root as ViewRootForTest).view
        val info: AccessibilityNodeInfo? = host.accessibilityNodeProvider.createAccessibilityNodeInfo(node.id)
        return info != null && info.isVisibleToUser && info.isImportantForAccessibility
    }

    private fun showPad(onOpenTransactions: () -> Unit = {}) {
        composeRule.setContent {
            EmmTheme {
                AddTransactionScreenContent(
                    state = AddTransactionUiState(today = LocalDate(2026, Month.AUGUST, 10)),
                    onIntent = {},
                    onClose = {},
                    onOpenTransactions = onOpenTransactions,
                    onSave = {},
                )
            }
        }
    }
}
