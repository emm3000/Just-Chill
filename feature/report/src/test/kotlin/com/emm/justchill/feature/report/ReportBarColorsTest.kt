package com.emm.justchill.feature.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.report.components.MonthReport
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1600dp-xhdpi")
class ReportBarColorsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)

    @Test
    fun `the current month is the only one in the accent`() {
        render(decemberReport)

        inBothThemes {
            assertEquals(colors.accent, monthBar("Diciembre").colorNearItsFoot())
            assertEquals(colors.borderFocus, monthBar("Noviembre").colorNearItsFoot())
        }
    }

    @Test
    fun `a closed month on its own page is in the ink of the text`() {
        render(novemberReport)

        inBothThemes {
            assertEquals(colors.textPrimary, monthBar("Noviembre").colorNearItsFoot())
            assertEquals(colors.borderFocus, monthBar("Octubre").colorNearItsFoot())
        }
    }

    @Test
    fun `what came in is a bar in the colour of income`() {
        render(decemberReport)

        inBothThemes { assertEquals(colors.success, amountBar("Entró").colorAtItsStart()) }
    }

    @Test
    fun `what went out in the current month is a bar in the accent`() {
        render(decemberReport)

        inBothThemes { assertEquals(colors.accent, amountBar("Salió").colorAtItsStart()) }
    }

    @Test
    fun `what went out in a closed month is a bar in the ink of the text`() {
        render(novemberReport)

        inBothThemes { assertEquals(colors.textPrimary, amountBar("Salió").colorAtItsStart()) }
    }

    @Test
    fun `nothing out is an empty track`() {
        render(decemberReport.copy(spend = Money.Zero))

        inBothThemes { assertEquals(colors.surface2, amountBar("Salió").colorAtItsStart()) }
    }

    @Test
    fun `the largest category fills its track`() {
        render(decemberReport)

        inBothThemes { assertEquals(colors.orange.ink, categoryBar("Comida").colorNearItsEnd()) }
    }

    @Test
    fun `a smaller category leaves its track in sight`() {
        render(decemberReport)

        inBothThemes { assertEquals(colors.surface2, categoryBar("Transporte").colorNearItsEnd()) }
    }

    private fun monthBar(name: String): SemanticsNodeInteraction =
        composeRule.onNodeWithContentDescription("$name: gastaste", substring = true)

    private fun amountBar(label: String): SemanticsNodeInteraction = composeRule.onNode(hasText(label))

    private fun categoryBar(name: String): SemanticsNodeInteraction =
        composeRule.onNode(hasText(name, substring = true))

    private fun SemanticsNodeInteraction.colorNearItsFoot(): Color =
        pixels().let { pixels: PixelMap -> pixels[pixels.width / 2, 2 * 118] }

    private fun SemanticsNodeInteraction.colorAtItsStart(): Color =
        pixels().let { pixels: PixelMap -> pixels[2 * 8, pixels.height - 2 * 7] }

    private fun SemanticsNodeInteraction.colorNearItsEnd(): Color = pixels().let { pixels: PixelMap ->
        val column: Int = pixels.width - 2 * 24
        val drawn: Set<Color> = setOf(colors.orange.ink, colors.blue.ink, colors.surface2)
        (pixels.height / 2 until pixels.height).map { row: Int -> pixels[column, row] }.first { it in drawn }
    }

    private fun SemanticsNodeInteraction.pixels(): PixelMap = captureToImage().toPixelMap()

    private fun inBothThemes(check: () -> Unit) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            check()
        }
    }

    private fun render(report: MonthReportUi) {
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                colors = LocalEmmColors.current
                Box(modifier = Modifier.background(colors.bg)) { MonthReport(report, onCategoryClick = {}) }
            }
        }
        composeRule.waitForIdle()
    }
}
