package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.report.MonthSpendUi
import com.emm.justchill.feature.report.MonthTiming
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val PIXELS_PER_DP: Int = 2
private const val PLOT_HEIGHT: Int = 128 * PIXELS_PER_DP

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class LimitLineTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)

    @Test
    fun `a limit over every bar is drawn at the top of the chart`() {
        render(november = Money(200_000L), december = Money(200_000L))

        inBothThemes { assertHeight(expected = 0, heightOfLineOver("Diciembre")) }
    }

    @Test
    fun `a limit under every bar crosses them at its height`() {
        render(november = Money(50_000L), december = Money(50_000L))

        inBothThemes {
            assertHeight(expected = PLOT_HEIGHT / 2, heightOfLineOver("Noviembre"))
            assertHeight(expected = PLOT_HEIGHT / 2, heightOfLineOver("Diciembre"))
        }
    }

    @Test
    fun `each month is crossed at the height of its own limit`() {
        render(november = Money(100_000L), december = Money(200_000L))

        inBothThemes {
            assertHeight(expected = PLOT_HEIGHT / 2, heightOfLineOver("Noviembre"))
            assertHeight(expected = 0, heightOfLineOver("Diciembre"))
        }
    }

    @Test
    fun `a month with no limit has no line beside one that has it`() {
        render(november = null, december = Money(200_000L))

        inBothThemes {
            assertNotNull(heightOfLineOver("Diciembre"))
            assertNull(heightOfLineOver("Noviembre"))
        }
    }

    @Test
    fun `months one under the other are crossed by their own limit`() {
        render(november = null, december = Money(999_999_900L), spend = Money(500_000_000L))

        inBothThemes {
            assertTrue(hasLineNearTheEndOf("Diciembre"))
            assertFalse(hasLineNearTheEndOf("Noviembre"))
        }
    }

    private fun assertHeight(expected: Int, actual: Int?) {
        val height: Int = assertNotNull(actual)
        assertTrue(abs(height - expected) <= PIXELS_PER_DP, "expected the line at $expected but it is at $height")
    }

    private fun heightOfLineOver(month: String): Int? {
        val bounds: Rect = boundsOf(month)
        val pixels: PixelMap = composeRule.onRoot().captureToImage().toPixelMap()
        val columns: IntRange = bounds.left.toInt() + 1 until bounds.right.toInt() - 1
        return (0 until PLOT_HEIGHT).firstOrNull { row: Int ->
            columns.any { column: Int -> pixels[column, bounds.top.toInt() + row] == colors.textSecondary }
        }
    }

    private fun hasLineNearTheEndOf(month: String): Boolean {
        val bounds: Rect = boundsOf(month)
        val pixels: PixelMap = composeRule.onRoot().captureToImage().toPixelMap()
        val barRows: IntRange = bounds.bottom.toInt() - 8 * PIXELS_PER_DP until bounds.bottom.toInt()
        val lastColumns: IntRange = bounds.right.toInt() - 4 * PIXELS_PER_DP until bounds.right.toInt()
        return barRows.any { row: Int ->
            lastColumns.any { column: Int -> pixels[column, row] == colors.textSecondary }
        }
    }

    private fun boundsOf(month: String): Rect = composeRule
        .onNodeWithContentDescription("$month: gastaste", substring = true)
        .fetchSemanticsNode()
        .boundsInRoot

    private fun inBothThemes(check: () -> Unit) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            check()
        }
    }

    private fun render(november: Money?, december: Money?, spend: Money = Money(100_000L)) {
        val limits: List<Money?> = listOf(null, null, null, null, november, december)
        val months: List<MonthSpendUi> = YearMonth.windowEndingAt(YearMonth(2026, Month.DECEMBER), limits.size)
            .zip(limits) { month: YearMonth, limit: Money? -> MonthSpendUi(month, spend, limit) }
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                colors = LocalEmmColors.current
                Box(modifier = Modifier.background(colors.bg)) {
                    Column {
                        LastMonths(title = "Tus últimos seis meses", months = months, timing = MonthTiming.Current)
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }
}
