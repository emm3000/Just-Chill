package com.emm.justchill.core.ui.sheets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val OTHER_DAY: String = "Elegir otro día"
private const val NEXT_MONTH: String = "Mes siguiente"
private const val PREVIOUS_MONTH: String = "Mes anterior"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class DaySheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var today: LocalDate by mutableStateOf(LocalDate.parse("2026-12-27"))
    private var day: LocalDate by mutableStateOf(LocalDate.parse("2026-12-27"))
    private val events: MutableList<String> = mutableListOf()

    @Test
    fun `the question is a heading`() {
        render()

        text("¿Cuándo fue?").assert(isHeading())
    }

    @Test
    fun `today is picked before the sheet leaves`() {
        render()

        text("Hoy").performClick()

        assertEquals(listOf("2026-12-27", "dismissed"), events)
    }

    @Test
    fun `yesterday crosses into the month before`() {
        today = LocalDate.parse("2027-01-01")
        render()

        text("Ayer").performClick()

        assertEquals(listOf("2026-12-31", "dismissed"), events)
    }

    @Test
    fun `the chosen option is the one with the check`() {
        render()

        text("Hoy").assertIsSelected()
        text("Ayer").assertIsNotSelected()
        text(OTHER_DAY).assertIsNotSelected()
        assertTrue(hasCheck("Hoy"))
        assertFalse(hasCheck("Ayer"))
    }

    @Test
    fun `a day of years ago is written under the option that opens the calendar`() {
        day = LocalDate.parse("2023-02-05")
        render()

        text("5 de febrero de 2023").assertIsDisplayed()
        text(OTHER_DAY).assertIsSelected()
        text("Hoy").assertIsNotSelected()
    }

    @Test
    fun `the calendar of a day of years ago opens on its month`() {
        day = LocalDate.parse("2023-02-05")
        renderCalendar()

        text("Febrero 2023").assertIsDisplayed()
        dayNode("domingo 5 de febrero").assertIsSelected()
    }

    @Test
    fun `a tap on a day of the calendar picks it before the sheet leaves`() {
        renderCalendar()

        dayNode("martes 15 de diciembre").performClick()

        assertEquals(listOf("2026-12-15", "dismissed"), events)
    }

    @Test
    fun `today can be picked in the calendar`() {
        renderCalendar()

        dayNode("Hoy, domingo 27 de diciembre").assertIsEnabled().performClick()

        assertEquals(listOf("2026-12-27", "dismissed"), events)
    }

    @Test
    fun `a tap on tomorrow picks nothing`() {
        renderCalendar()

        dayNode("lunes 28 de diciembre").assertIsDisplayed().performTouchInput { click() }

        assertEquals(emptyList(), events)
    }

    @Test
    fun `tomorrow is read as not available`() {
        renderCalendar()

        dayNode("lunes 28 de diciembre").assertIsNotEnabled()
    }

    @Test
    fun `the month after today's cannot be opened`() {
        renderCalendar()

        described(NEXT_MONTH).assertIsNotEnabled().performTouchInput { click() }

        text("Diciembre 2026").assertIsDisplayed()
    }

    @Test
    fun `from the month before the next one is today's`() {
        renderCalendar()
        described(PREVIOUS_MONTH).performClick()
        text("Noviembre 2026").assertIsDisplayed()

        described(NEXT_MONTH).assertIsEnabled().performClick()

        text("Diciembre 2026").assertIsDisplayed()
    }

    @Test
    fun `a saved day of this month still to come is shown chosen without being available`() {
        day = LocalDate.parse("2026-12-30")
        render()
        text("30 de diciembre de 2026").assertIsDisplayed()

        text(OTHER_DAY).performClick()

        dayNode("miércoles 30 de diciembre").assertIsSelected().assertIsNotEnabled()
    }

    @Test
    fun `the calendar of a saved day in a month to come opens on today's month`() {
        day = LocalDate.parse("2027-03-10")
        renderCalendar()

        text("Diciembre 2026").assertIsDisplayed()
        described(NEXT_MONTH).assertIsNotEnabled()
    }

    @Test
    fun `leaving picks nothing`() {
        renderCalendar()

        checkNotNull(ShadowDialog.getLatestDialog()).onBackPressed()
        composeRule.waitForIdle()

        assertEquals(listOf("dismissed"), events)
    }

    @Test
    fun `at midnight the day that was today becomes yesterday`() {
        render()

        today = LocalDate.parse("2026-12-28")

        text("Ayer").assertIsSelected()
        text("Hoy").assertIsNotSelected().performClick()
        assertEquals(listOf("2026-12-28", "dismissed"), events)
    }

    @Test
    fun `at the midnight that ends a month the calendar can open the new one`() {
        today = LocalDate.parse("2026-12-31")
        day = today
        renderCalendar()
        described(NEXT_MONTH).assertIsNotEnabled()

        today = LocalDate.parse("2027-01-01")
        described(NEXT_MONTH).assertIsEnabled().performClick()

        dayNode("Hoy, viernes 1 de enero").assertIsEnabled()
        dayNode("sábado 2 de enero").assertIsNotEnabled()
    }

    @Test
    fun `the open month survives a recreation`() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { Sheet() }
        composeRule.waitForIdle()
        text(OTHER_DAY).performClick()
        described(PREVIOUS_MONTH).performClick()
        text("Noviembre 2026").assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        text("Noviembre 2026").assertIsDisplayed()
    }

    @Test
    fun `the change of month is announced`() {
        renderCalendar()

        text("Diciembre 2026")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `a week starts on Monday`() {
        renderCalendar()

        val monday: DpRect = dayNode("lunes 7 de diciembre").getUnclippedBoundsInRoot()
        val sunday: DpRect = dayNode("domingo 13 de diciembre").getUnclippedBoundsInRoot()
        val firstDay: DpRect = dayNode("martes 1 de diciembre").getUnclippedBoundsInRoot()

        assertEquals(monday.top, sunday.top)
        assertEquals(12f, monday.left.value, absoluteTolerance = 0.5f)
        assertEquals(348f, sunday.right.value, absoluteTolerance = 0.5f)
        assertEquals(monday.right.value, firstDay.left.value, absoluteTolerance = 0.5f)
    }

    @Test
    fun `every day has 48dp of touch on the narrowest phone`() {
        renderCalendar()

        daysOfDecember().forEach { words: String ->
            val bounds: DpRect = dayNode(words).getUnclippedBoundsInRoot()
            assertTrue(bounds.width >= 47.9.dp && bounds.height >= 47.9.dp, "$words is $bounds")
        }
    }

    @Test
    fun `the steps between months stay in place in a month of six weeks`() {
        renderCalendar()
        val inDecember: Dp = described(PREVIOUS_MONTH).getUnclippedBoundsInRoot().top

        described(PREVIOUS_MONTH).performClick()

        text("Noviembre 2026").assertIsDisplayed()
        dayNode("lunes 30 de noviembre").assertIsDisplayed()
        assertEquals(inDecember, described(PREVIOUS_MONTH).getUnclippedBoundsInRoot().top)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every option is whole on the smallest phone at font scale 1_3`() {
        day = LocalDate.parse("2026-09-22")
        render()

        listOf("¿Cuándo fue?", "Hoy", "Ayer", OTHER_DAY, "22 de septiembre de 2026").forEach(::assertWhole)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `the whole calendar fits the smallest phone at font scale 1_3`() {
        day = LocalDate.parse("2026-11-30")
        renderCalendar()

        listOf("¿Cuándo fue?", "Noviembre 2026").forEach(::assertWhole)
        (1..30).forEach { number: Int -> assertWhole("$number") }
        assertTrue(text("¿Cuándo fue?").getUnclippedBoundsInRoot().top >= 0.dp)
        assertTrue(dayNode("lunes 30 de noviembre").getUnclippedBoundsInRoot().bottom <= 640.dp)
    }

    @Test
    fun `each day stands on the ground of its state in both themes`() {
        day = LocalDate.parse("2026-12-22")
        renderCalendar()

        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            assertEquals(colors.textPrimary, groundOf("martes 22 de diciembre"), "dark is $dark")
            assertEquals(colors.surface1, groundOf("miércoles 23 de diciembre"), "dark is $dark")
            assertEquals(colors.bg, groundOf("lunes 28 de diciembre"), "dark is $dark")
        }
    }

    private fun groundOf(words: String): Color {
        val bounds: DpRect = dayNode(words).getUnclippedBoundsInRoot()
        return composeRule.onNode(isDialog()).colorAt(bounds.left + 24.dp, bounds.top + 6.dp)
    }

    private fun hasCheck(label: String): Boolean {
        val bounds: DpRect = text(label).getUnclippedBoundsInRoot()
        val centre: Dp = bounds.top + bounds.height / 2
        val row: List<Color> = (318..338).map { x: Int ->
            composeRule.onNode(isDialog()).colorAt(x.dp, centre)
        }
        return row.any { color: Color -> color != colors.bg }
    }

    private fun daysOfDecember(): List<String> = listOf(
        "martes 1 de diciembre",
        "lunes 7 de diciembre",
        "domingo 13 de diciembre",
        "Hoy, domingo 27 de diciembre",
        "jueves 31 de diciembre",
    )

    private fun assertWhole(words: String) {
        val node: SemanticsNodeInteraction = composeRule.onNodeWithText(words, useUnmergedTree = true)
        assertFalse(node.isTextCut() || node.isWordBroken(), "$words is not whole")
    }

    private fun text(words: String): SemanticsNodeInteraction = composeRule.onNodeWithText(words)

    private fun described(words: String): SemanticsNodeInteraction = composeRule.onNodeWithContentDescription(words)

    private fun dayNode(words: String): SemanticsNodeInteraction = described(words)

    private fun renderCalendar() {
        render()
        text(OTHER_DAY).performClick()
        composeRule.waitForIdle()
    }

    private fun render() {
        composeRule.setContent { Sheet() }
        composeRule.waitForIdle()
    }

    @Composable
    private fun Sheet() {
        EmmTheme(isDark = isDark) {
            colors = LocalEmmColors.current
            DaySheet(
                day = day,
                today = today,
                onPick = { picked: LocalDate -> events += picked.toString() },
                onDismiss = { events += "dismissed" },
            )
        }
    }
}
