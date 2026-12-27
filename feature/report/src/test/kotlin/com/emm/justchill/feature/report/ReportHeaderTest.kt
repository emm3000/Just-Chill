package com.emm.justchill.feature.report

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class ReportHeaderTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val contentColumn: Dp = 16.dp

    private val roundingTolerance: Float = 0.5f

    @Test
    fun `the share button ends on the content column`() {
        renderReport()

        val rootEnd: Dp = composeRule.onRoot().getUnclippedBoundsInRoot().right
        val buttonEnd: Dp = composeRule
            .onNodeWithContentDescription("Compartir reporte")
            .getUnclippedBoundsInRoot()
            .right

        assertEquals(contentColumn.value, (rootEnd - buttonEnd).value, roundingTolerance)
    }

    private fun renderReport() {
        composeRule.setContent {
            EmmTheme {
                ReportScreen(
                    state = ReportUiState(
                        month = YearMonth(2026, Month.MAY),
                        isMonthEmpty = true,
                    ),
                    onAddTransaction = {},
                    onIntent = {},
                )
            }
        }
    }
}
