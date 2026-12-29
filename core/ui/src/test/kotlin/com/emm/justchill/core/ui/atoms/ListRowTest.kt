package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emm.justchill.core.ui.KeyboardMode
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.hasPixelOf
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
import com.emm.justchill.core.ui.talkBackNodes
import com.emm.justchill.core.ui.textLayout
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val ROW: String = "row"
private const val LEAD: String = "lead"
private const val BAR: String = "bar"
private const val LONG_NAME: String = "Cuota inicial del departamento de mis padres en Arequipa, segunda parte"
private const val LONG_WORD: String = "Supermercado"
private const val LARGEST: String = "S/\u00A09,999,999.99"
private const val SHARE: String = "32\u00A0%"
private const val PART: String = "S/\u00A015.00"
private const val OPENS: String = "Ver el movimiento"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class ListRowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var opened: Int = 0

    @Test
    fun `a row of two lines is 60dp tall`() {
        render(title = "Almuerzo", secondLine = "Comida · Yape")

        row().assertHeightIsEqualTo(60.dp)
    }

    @Test
    fun `a row of one line is 60dp tall`() {
        render(title = "Yape")

        row().assertHeightIsEqualTo(60.dp)
    }

    @Test
    fun `what a row holds starts and ends 20dp from the edges`() {
        render(title = "Almuerzo")

        assertEquals(20.dp, composeRule.onNodeWithTag(LEAD, useUnmergedTree = true).getUnclippedBoundsInRoot().left)
        assertEquals(340.dp, boundsOf("S/\u00A018.00").right)
    }

    @Test
    @Config(fontScale = 2f)
    fun `the largest amount is whole under a long name at font scale 2`() {
        render(title = LONG_WORD, secondLine = LONG_NAME, end = RowEnd.Amount(LARGEST))

        assertAmountIsWhole(LARGEST)
        assertFalse(text(LONG_WORD).isTextCut() || text(LONG_WORD).isWordBroken())
        assertTrue(boundsOf(LONG_NAME).bottom <= boundsOf(LARGEST).top)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `the largest amount is whole beside a long name`() {
        render(title = LONG_NAME, secondLine = LONG_NAME, end = RowEnd.Amount(LARGEST))

        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            assertAmountIsWhole(LARGEST)
        }
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `the amount keeps its size beside a long name`() {
        render(title = LONG_NAME, end = RowEnd.Amount(LARGEST))

        assertEquals(18.sp, text(LARGEST).textLayout().layoutInput.style.fontSize)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a name too long for two lines ends in an ellipsis`() {
        render(title = LONG_NAME, end = RowEnd.Amount("S/\u00A01,234.50"))

        assertEquals(2, text(LONG_NAME).textLayout().lineCount)
        assertTrue(text(LONG_NAME).isTextCut())
        assertAmountIsWhole("S/\u00A01,234.50")
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a name that fits in two lines is whole beside its amount`() {
        val name: String = "Almuerzo de cumpleaños"
        render(title = name, end = RowEnd.Amount("S/\u00A0120.00"))

        assertEquals(2, text(name).textLayout().lineCount)
        assertFalse(text(name).isTextCut() || text(name).isWordBroken())
        assertTrue(boundsOf(name).right <= boundsOf("S/\u00A0120.00").left)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `an amount goes under a name when a word does not fit beside it`() {
        render(title = LONG_WORD, end = RowEnd.Amount(LARGEST))

        assertFalse(text(LONG_WORD).isTextCut() || text(LONG_WORD).isWordBroken())
        assertAmountIsWhole(LARGEST)
        assertTrue(boundsOf(LONG_WORD).bottom <= boundsOf(LARGEST).top)
        assertEquals(340.dp, boundsOf(LARGEST).right)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `an amount stays beside a name whose words fit`() {
        render(title = LONG_WORD, end = RowEnd.Amount("S/\u00A018.00"))

        assertFalse(text(LONG_WORD).isWordBroken())
        assertTrue(boundsOf(LONG_WORD).right <= boundsOf("S/\u00A018.00").left)
        assertTrue(boundsOf(LONG_WORD).bottom > boundsOf("S/\u00A018.00").top)
    }

    @Test
    fun `a row is one stop for TalkBack`() {
        render(title = "Almuerzo", secondLine = "Comida · Yape", action = opens())

        assertEquals(1, row().talkBackNodes().size)
        row().assert(readsAll("Almuerzo", "Comida · Yape", "S/\u00A018.00"))
    }

    @Test
    fun `a row that opens nothing is one stop for TalkBack too`() {
        render(title = "Yape", secondLine = "17 movimientos")

        assertEquals(1, row().talkBackNodes().size)
        row().assert(readsAll("Yape", "17 movimientos", "S/\u00A018.00"))
        composeRule.onNode(hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun `a row says what it opens`() {
        render(title = "Almuerzo", action = opens())

        assertEquals(OPENS, row().fetchSemanticsNode().config[SemanticsActions.OnClick].label)
        row().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    @Test
    fun `pressing a row opens it`() {
        render(title = "Almuerzo", action = opens())

        row().performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `a signed amount is said in words`() {
        val spoken: String = "Ingreso S/\u00A0700.00"
        val income = RowEnd.Amount(text = "+S/\u00A0700.00", tone = AmountTone.Pos, spokenText = spoken)
        render(title = "Sueldo", end = income, action = opens())

        assertEquals(listOf(spoken), row().fetchSemanticsNode().config[SemanticsProperties.ContentDescription])
    }

    @Test
    fun `money that came in is written in success`() {
        render(title = "Sueldo", end = RowEnd.Amount(text = "+S/\u00A0700.00", tone = AmountTone.Pos))

        assertTrue(text("+S/\u00A0700.00").hasPixelOf(colors.success))
    }

    @Test
    fun `a chevron without anything to open is refused`() {
        val failure: IllegalArgumentException = assertFailsWith { render(title = "Tema", end = RowEnd.Chevron) }

        assertEquals("A chevron says that the row opens something", failure.message)
    }

    @Test
    fun `a detail of the title follows it on its line`() {
        render(title = "Comida", titleDetail = SHARE)

        assertTrue(boundsOf("Comida").right <= boundsOf(SHARE).left)
        assertTrue(boundsOf(SHARE).top < boundsOf("Comida").bottom)
        row().assert(readsAll("Comida", SHARE, "S/\u00A018.00"))
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a detail of the title is whole when the name gives way`() {
        render(title = LONG_NAME, titleDetail = SHARE, end = RowEnd.Amount(LARGEST))

        assertTrue(text(LONG_NAME).isTextCut())
        assertFalse(text(SHARE).isTextCut())
        assertEquals(1, text(SHARE).textLayout().lineCount)
        assertAmountIsWhole(LARGEST)
    }

    @Test
    fun `a label over the title is read before it`() {
        render(title = "Salidas", labelAbove = "En qué", end = RowEnd.Chevron, action = opens())

        assertTrue(boundsOf("En qué").bottom <= boundsOf("Salidas").top)
        row().assert(readsAll("En qué", "Salidas"))
    }

    @Test
    fun `a row that is dangerous writes its title in danger`() {
        render(title = "Eliminar mi cuenta", isDanger = true, end = RowEnd.Bare, action = opens())

        assertTrue(text("Eliminar mi cuenta").hasPixelOf(colors.danger))
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a second line that has to be whole takes the lines it needs`() {
        val date: String = "Desde el 22 de noviembre de 2025"
        render(title = "Ana", secondLine = date, isSecondLineWhole = true, end = RowEnd.Amount(LARGEST))

        assertTrue(text(date).textLayout().lineCount > 2)
        assertFalse(text(date).isTextCut() || text(date).isWordBroken())
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `any other second line ends at two`() {
        render(title = "Ana", secondLine = LONG_NAME, end = RowEnd.Amount(LARGEST))

        assertEquals(2, text(LONG_NAME).textLayout().lineCount)
    }

    @Test
    fun `a row with nothing at its end gives the text all its width`() {
        render(title = LONG_NAME, end = RowEnd.Bare)

        assertTrue(boundsOf(LONG_NAME).right > 320.dp)
        composeRule.onNode(hasClickAction()).assertDoesNotExist()
        assertEquals(1, row().talkBackNodes().size)
    }

    @Test
    fun `the chosen option is a radio button that says so`() {
        render(title = "Efectivo", end = RowEnd.Check(isSelected = true), action = opens())

        row().assertIsSelected().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        assertTrue(row().hasPixelOf(colors.textPrimary, from = 316.dp))
    }

    @Test
    fun `a row chosen among several is a checked box`() {
        render(title = "Yape", end = RowEnd.Check(isSelected = true, canChooseSeveral = true), action = opens())

        row().assertIsOn().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
    }

    @Test
    fun `an option that is not chosen has no check`() {
        render(title = "Yape", end = RowEnd.Check(isSelected = false), action = opens())

        row().assertIsNotSelected()
        assertFalse(row().hasPixelOf(colors.textPrimary, from = 316.dp))
    }

    @Test
    fun `a check without anything to choose is refused`() {
        val failure: IllegalArgumentException = assertFailsWith {
            render(title = "Yape", end = RowEnd.Check(isSelected = true))
        }

        assertEquals("A check says that the row can be chosen", failure.message)
    }

    @Test
    fun `each control at the end is a stop of its own`() {
        render(title = "Ana Torres", end = splitControls())

        assertEquals(3, row().talkBackNodes().size)
        composeRule.onNodeWithText(PART).performClick()
        composeRule.onNodeWithContentDescription("Quitar a Ana").performClick()

        assertEquals(2, opened)
    }

    @Test
    fun `a chip at the end is whole at font scale 1`() {
        assertChipIsWhole()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a chip at the end is whole at font scale 1_3`() {
        assertChipIsWhole()
    }

    @Test
    @Config(fontScale = 2f)
    fun `a chip at the end is whole at font scale 2`() {
        assertChipIsWhole()
    }

    @Test
    fun `a row with an action of its own keeps its controls apart`() {
        val pressed: MutableList<String> = mutableListOf()
        render(
            title = "Ana Torres",
            end = RowEnd.Controls(edgeGiveback = 0.dp) { EmmChip(label = PART, onClick = { pressed += "chip" }) },
            action = LabeledAction(label = OPENS, onClick = { pressed += "row" }),
        )

        assertEquals(2, row().talkBackNodes().size)
        composeRule.onNodeWithText(PART).performClick()
        row().performTouchInput { click(Offset(40.dp.toPx(), centerY)) }

        assertEquals(listOf("chip", "row"), pressed)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a long word is whole beside its detail and over the largest amount`() {
        render(title = "Electrodomésticos", titleDetail = "100\u00A0%", end = RowEnd.Amount(LARGEST))

        assertFalse(text("Electrodomésticos").isTextCut() || text("Electrodomésticos").isWordBroken())
        assertTrue(boundsOf("Electrodomésticos").right <= boundsOf("100\u00A0%").left)
        assertAmountIsWhole(LARGEST)
    }

    @Test
    @Config(fontScale = 2f)
    fun `a detail and an amount are whole with a long word at font scale 2`() {
        render(title = "Electrodomésticos", titleDetail = "100\u00A0%", end = RowEnd.Amount(LARGEST))

        assertFalse(text("Electrodomésticos").isTextCut() || text("100\u00A0%").isTextCut())
        assertTrue(boundsOf("100\u00A0%").right <= 340.dp)
        assertAmountIsWhole(LARGEST)
    }

    @Test
    fun `a control at the end is drawn on the column`() {
        render(title = "Ana Torres", end = splitControls())

        assertEquals(352.dp, composeRule.onNodeWithContentDescription("Quitar a Ana").getUnclippedBoundsInRoot().right)
    }

    @Test
    fun `what goes under spans the text with its amount`() {
        render(title = "Comida", under = { Box(Modifier.fillMaxWidth().height(8.dp).testTag(BAR)) })

        val bar: DpRect = composeRule.onNodeWithTag(BAR, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(boundsOf("Comida").left, bar.left)
        assertEquals(boundsOf("S/\u00A018.00").right, bar.right)
        assertTrue(boundsOf("S/\u00A018.00").bottom <= bar.top)
    }

    @Test
    fun `the ground answers while the finger is down`() {
        render(title = "Almuerzo", action = opens())
        assertEquals(colors.bg, row().colorAt(10.dp, 30.dp))

        row().performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(500)

        assertEquals(colors.surface1, row().colorAt(10.dp, 30.dp))
    }

    @Test
    fun `focus from a keyboard draws a ring inside the row`() {
        render(title = "Almuerzo", action = opens())
        assertEquals(colors.bg, row().colorAt(180.dp, 1.dp))

        row().performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.waitForIdle()

        assertEquals(colors.accentInk, row().colorAt(180.dp, 1.dp))
    }

    @Test
    @Config(fontScale = 2f)
    fun `the ring keeps its corner when the row grows with the font`() {
        render(title = LONG_NAME, secondLine = LONG_NAME, action = opens())
        row().performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.waitForIdle()

        row().assertHeightIsAtLeast(120.dp)
        assertEquals(colors.accentInk, row().colorAt(26.dp, 1.dp))
    }

    private fun assertAmountIsWhole(amount: String) {
        assertEquals(1, text(amount).textLayout().lineCount)
        assertFalse(text(amount).isTextCut())
        assertTrue(boundsOf(amount).right <= 340.dp)
        assertTrue(boundsOf(amount).left >= 20.dp)
    }

    private fun assertChipIsWhole() {
        render(title = "Ana Torres", end = splitControls())

        assertFalse(text(PART).isTextCut() || text(PART).isWordBroken())
        assertEquals(1, text(PART).textLayout().lineCount)
        assertEquals(15.sp, text(PART).textLayout().layoutInput.style.fontSize)
        assertTrue(boundsOf(PART).left >= 76.dp)
    }

    private fun splitControls(): RowEnd = RowEnd.Controls(edgeGiveback = 12.dp) {
        EmmChip(label = PART, onClick = { opened++ })
        HeaderButton(icon = Icons.Rounded.Close, contentDescription = "Quitar a Ana", onClick = { opened++ })
    }

    private fun SemanticsNodeInteraction.hasPixelOf(color: Color, from: Dp): Boolean =
        (0 until 24).any { x: Int -> (18 until 42).any { y: Int -> colorAt(from + x.dp, y.dp) == color } }

    private fun opens(): LabeledAction = LabeledAction(label = OPENS, onClick = { opened++ })

    private fun readsAll(vararg words: String): SemanticsMatcher =
        SemanticsMatcher("reads ${words.toList()}") { node: SemanticsNode ->
            node.config[SemanticsProperties.Text].map { it.text } == words.toList()
        }

    private fun row(): SemanticsNodeInteraction = composeRule.onNodeWithTag(ROW)

    private fun text(words: String): SemanticsNodeInteraction =
        composeRule.onNodeWithText(words, useUnmergedTree = true)

    private fun boundsOf(words: String): DpRect = text(words).getUnclippedBoundsInRoot()

    private fun render(
        title: String,
        titleDetail: String? = null,
        labelAbove: String? = null,
        isDanger: Boolean = false,
        secondLine: String? = null,
        end: RowEnd = RowEnd.Amount("S/\u00A018.00"),
        action: LabeledAction? = null,
        under: (@Composable () -> Unit)? = null,
        isSecondLineWhole: Boolean = false,
    ) {
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                colors = LocalEmmColors.current
                CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) {
                    Column(modifier = Modifier.fillMaxSize().background(colors.bg)) {
                        ListRow(
                            title = title,
                            titleDetail = titleDetail,
                            labelAbove = labelAbove,
                            isDanger = isDanger,
                            secondLine = secondLine,
                            isSecondLineWhole = isSecondLineWhole,
                            end = end,
                            action = action,
                            under = under,
                            lead = { IconPlate(icon = Icons.Rounded.Speed, modifier = Modifier.testTag(LEAD)) },
                            modifier = Modifier.testTag(ROW),
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }
}
