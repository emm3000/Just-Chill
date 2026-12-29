package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.talkBackNodes
import com.emm.justchill.core.ui.textLayout
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val LINE: String = "line"
private const val FRAME_MS: Long = 50
private const val FRAMES_IN_A_SECOND: Int = 20
private const val LINE_BOX_AT_FULL_SIZE_DP: Float = 106f
private const val EIGHTEEN: String = "S/\u00A018"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class TypedAmountLineTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var typed: TypedAmount by mutableStateOf(TypedAmount())
    private var unrelated: Int by mutableIntStateOf(0)
    private var maxHeight: Dp by mutableStateOf(Dp.Infinity)

    @Test
    fun `the amount is written in typedInk in both themes`() {
        render("18")

        inBothThemes { assertEquals(colors.typedInk, inkOf("18"), "dark is $isDark") }
    }

    @Test
    fun `the amount sits on typedGround in Claro`() {
        render("18")
        isDark = false
        composeRule.waitForIdle()

        assertEquals(colors.typedGround, line().colorAt(300.dp, 20.dp))
    }

    @Test
    fun `the amount sits on the page's ground in Oscuro`() {
        render("18")

        assertEquals(colors.bg, line().colorAt(300.dp, 20.dp))
    }

    @Test
    fun `an amount of zero is grey in both themes`() {
        render("")

        inBothThemes {
            listOf("" to "0", "0" to "0", "0." to "0.", "0.0" to "0.0").forEach { [text: String, shown: String] ->
                typed = TypedAmount(text)
                composeRule.waitForIdle()
                assertEquals(colors.textSecondary, inkOf(shown), "typed is \"$text\", dark is $isDark")
            }
        }
    }

    @Test
    fun `the smallest amount past zero takes typedInk in both themes`() {
        render("0.01")

        inBothThemes { assertEquals(colors.typedInk, inkOf("0.01"), "dark is $isDark") }
    }

    @Test
    fun `the currency takes the ink of its ground in both themes`() {
        render("")

        inBothThemes { assertEquals(colors.typedCurrencyInk, inkOf("S/"), "dark is $isDark") }
    }

    @Test
    fun `a short amount takes the whole size of its role`() {
        render("18")

        assertEquals(LINE_BOX_AT_FULL_SIZE_DP, drawnLineHeight("18"), absoluteTolerance = 1f)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `the longest amount shrinks to one whole line at font scale 1_3`() {
        render("9999999.99")

        inBothThemes {
            assertEquals(1, amount("9,999,999.99").textLayout().lineCount)
            assertFalse(amount("9,999,999.99").isTextCut())
            assertTrue(drawnLineHeight("9,999,999.99") < LINE_BOX_AT_FULL_SIZE_DP - 1f)
        }
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `the amount shrinks to the height it is given at font scale 1_3`() {
        render("18", maxHeight = 56.dp)

        inBothThemes {
            assertFalse(amount("18").isTextCut())
            assertTrue(drawnLineHeight("18") <= 56f)
        }
    }

    @Test
    fun `the amount takes its whole size again when the height it lost comes back`() {
        render("18.50")

        resizeTo(40.dp)
        assertFalse(amount("18.50").isTextCut())
        assertTrue(drawnLineHeight("18.50") <= 40f)

        resizeTo(Dp.Infinity)
        assertEquals(LINE_BOX_AT_FULL_SIZE_DP, drawnLineHeight("18.50"), absoluteTolerance = 1f)
    }

    @Test
    fun `the currency takes its whole size again when the height it lost comes back`() {
        render("18.50")
        val wholeHeight: Float = drawnLineHeight("S/")

        resizeTo(24.dp)
        assertFalse(amount("S/").isTextCut())
        assertTrue(drawnLineHeight("S/") <= 24f)

        resizeTo(Dp.Infinity)
        assertEquals(wholeHeight, drawnLineHeight("S/"))
    }

    @Test
    fun `the currency is whole at 40dp of height`() {
        render("18", maxHeight = 40.dp)

        inBothThemes { assertFalse(amount("S/").isTextCut(), "dark is $isDark") }
    }

    @Test
    @Config(fontScale = 2f)
    fun `the currency is whole at 48dp of height at font scale 2`() {
        render("18", maxHeight = 48.dp)

        inBothThemes { assertFalse(amount("S/").isTextCut(), "dark is $isDark") }
    }

    @Test
    fun `the currency keeps its role's size when there is room`() {
        render("9999999.99")

        assertTrue(drawnLineHeight("S/") >= 34f)
    }

    @Test
    fun `the line keeps its height while the amount grows`() {
        render("")
        val heightWhenEmpty: Int = line().fetchSemanticsNode().size.height

        typed = TypedAmount("9999999.99")
        composeRule.waitForIdle()

        assertEquals(heightWhenEmpty, line().fetchSemanticsNode().size.height)
    }

    @Test
    fun `the place of the amount is announced from the start`() {
        render("")

        line().assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `the amount is one thing for TalkBack`() {
        render("18")

        assertEquals(listOf(line().fetchSemanticsNode().id), line().talkBackNodes())
        assertEquals(EIGHTEEN, told())
    }

    @Test
    fun `each key that is taken tells the amount once`() {
        render("")

        assertEquals(listOf<String?>("S/\u00A01"), toldAfter(KeypadKey.Digit(1)))
        assertEquals(listOf<String?>(EIGHTEEN), toldAfter(KeypadKey.Digit(8)))
        assertEquals(listOf<String?>("$EIGHTEEN, punto"), toldAfter(KeypadKey.Point))
        assertEquals(listOf<String?>(EIGHTEEN), toldAfter(KeypadKey.DeleteLast))
        assertEquals(listOf<String?>("Sin monto"), toldAfter(KeypadKey.DeleteAll))
    }

    @Test
    fun `a key that is refused tells the same amount again`() {
        render("18.50")

        repeat(2) { assertEquals(listOf(null, "S/\u00A018.50"), toldAfter(KeypadKey.Digit(9))) }
    }

    @Test
    fun `a recomposition does not tell the amount again`() {
        render("18")

        unrelated++

        assertEquals(listOf<String?>(EIGHTEEN), toldInTheNextSecond())
    }

    private fun toldAfter(key: KeypadKey): List<String?> {
        type(key)
        return toldInTheNextSecond()
    }

    private fun type(key: KeypadKey) {
        typed = typed.after(key)
        composeRule.waitForIdle()
    }

    private fun toldInTheNextSecond(): List<String?> {
        val told: MutableList<String?> = mutableListOf(told())
        repeat(FRAMES_IN_A_SECOND) {
            composeRule.mainClock.advanceTimeBy(FRAME_MS)
            val now: String? = told()
            if (now != told.last()) told += now
        }
        return told
    }

    private fun told(): String? =
        line().fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)?.single()

    private fun inBothThemes(check: () -> Unit) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            check()
        }
    }

    private fun line(): SemanticsNodeInteraction = composeRule.onNodeWithTag(LINE)

    private fun amount(shown: String): SemanticsNodeInteraction =
        composeRule.onNodeWithText(shown, substring = true, useUnmergedTree = true)

    private fun inkOf(shown: String): Color = amount(shown).textLayout().layoutInput.style.color

    private fun drawnLineHeight(shown: String): Float {
        val layout: TextLayoutResult = amount(shown).textLayout()
        return layout.multiParagraph.height / layout.layoutInput.density.density
    }

    private fun resizeTo(height: Dp) {
        maxHeight = height
        composeRule.waitForIdle()
    }

    private fun render(text: String, maxHeight: Dp = Dp.Infinity) {
        typed = TypedAmount(text)
        this.maxHeight = maxHeight
        composeRule.setContent {
            ControlOnGround(isDark = isDark) {
                colors = LocalEmmColors.current
                Box(modifier = Modifier.heightIn(max = this@TypedAmountLineTest.maxHeight)) {
                    TypedAmountLine(typed = typed, modifier = Modifier.testTag(LINE).layoutId(unrelated))
                }
            }
        }
        composeRule.waitForIdle()
    }
}
