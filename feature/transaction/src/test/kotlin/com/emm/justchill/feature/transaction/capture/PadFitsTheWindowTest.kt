package com.emm.justchill.feature.transaction.capture

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.feature.transaction.isTextCut
import com.emm.justchill.feature.transaction.textLayout
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val START_WITH_DRAWING: Float = 44f

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w1000dp-h1000dp-mdpi")
class PadFitsTheWindowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val window: PadWindow = PadWindow(composeRule)

    private val longNames: List<String> =
        listOf("Supermercado", "Transporte público", "Restaurantes", "Taxi", "Servicios básicos")

    private val prompts: Map<String, AddTransactionUiState> = mapOf(
        "¿En qué? Toca y queda guardado" to longestPad(),
        "No se guardó. Toca la categoría otra vez" to longestPad().copy(attempt = SaveAttempt.Failed),
        "Ya lo habías anotado. Toca para anotar otro" to longestPad().copy(
            attempt = SaveAttempt.AlreadyNoted(canNoteAnother = true),
        ),
        "¿Cuánto fue?" to longestPad(typed = ""),
    )

    @Test
    fun `nothing is cut on the smallest phone at a larger font`() {
        window.fontScale = 1.3f
        window.show()

        prompts.forEach { [prompt: String, state: AddTransactionUiState] ->
            listOf(true, false).forEach { isDark: Boolean ->
                window.state = state
                window.isDark = isDark
                composeRule.waitForIdle()

                (longNames + prompt + "Más" + "Yape" + "Hoy" + "Nota").forEach { text: String ->
                    assertFalse(window.isCut(text), "$text is cut, dark is $isDark")
                }
                assertEveryControlIsInside()
            }
        }
    }

    @Test
    fun `every control stays inside the window at every size`() {
        window.state = longestPad()
        window.show()

        listOf(360 to 568, 360 to 496, 320 to 568, 360 to 656, 390 to 772, 412 to 843).forEach { [width, height] ->
            listOf(1f, 1.3f).forEach { fontScale: Float ->
                window.width = width.dp
                window.height = height.dp
                window.fontScale = fontScale
                composeRule.waitForIdle()

                assertEveryKeyIsWhole("$width x $height at $fontScale")
            }
        }
    }

    @Test
    fun `the keys stay when the font leaves no room for three rows`() {
        window.state = longestPad()
        window.fontScale = 2f
        window.show()

        assertEveryKeyIsWhole("the largest font")
    }

    @Test
    fun `all the drawings leave as soon as one word does not fit beside its own`() {
        window.state = padWith(*longNames.toTypedArray())
        window.width = 420.dp
        window.height = 772.dp
        window.show()
        val wordWidth: Float = window.label("Supermercado").fetchSemanticsNode().boundsInRoot.width

        val drawnByWidth: Map<Int, Boolean> = (420 downTo 300 step 2).associateWith { width: Int ->
            window.width = width.dp
            composeRule.waitForIdle()
            val starts: Set<Float> = longNames.map(window::startOf).toSet()
            assertEquals(1, starts.size, "the drawings leave together at $width")
            starts.single() == START_WITH_DRAWING
        }

        val expected: Map<Int, Boolean> = drawnByWidth.mapValues { [width: Int, _] ->
            val roomForTheWord: Int = (width - 40 - 8) / 2 - 44 - 16
            wordWidth <= roomForTheWord
        }
        assertEquals(expected, drawnByWidth)
        assertEquals(setOf(true, false), drawnByWidth.values.toSet())
    }

    @Test
    fun `more keeps its drawing when the categories lose theirs`() {
        window.state = padWith(*longNames.toTypedArray())
        window.fontScale = 1.3f
        window.show()

        assertEquals(16f, window.startOf("Supermercado"))
        assertEquals(START_WITH_DRAWING, window.startOf("Más"))
    }

    @Test
    fun `a chip does not move when a tap finds no amount`() {
        window.state = longestPad(typed = "")
        window.show()
        val before: List<Rect> = longNames.map(::boundsOf)

        window.state = window.state.copy(attempt = SaveAttempt.Refused(MissingField.Amount))
        composeRule.waitForIdle()

        assertEquals(before, longNames.map(::boundsOf))
    }

    @Test
    fun `the amount is whole while a keyboard is open and as large as before once it closes`() {
        window.state = longestPad(typed = "18.50")
        window.height = 772.dp
        window.show()

        listOf(1f, 1.3f, 2f).forEach { fontScale: Float ->
            listOf(true, false).forEach { isDark: Boolean ->
                val where: String = "font scale $fontScale, dark is $isDark"
                window.fontScale = fontScale
                window.isDark = isDark
                composeRule.waitForIdle()
                val heightBefore: Float = drawnAmountHeight()

                showKeyboard(height = 300.dp)
                assertFalse(shownAmount().isTextCut(), where)
                assertTrue(drawnAmountHeight() < heightBefore, where)

                showKeyboard(height = 0.dp)
                assertEquals(heightBefore, drawnAmountHeight(), where)
            }
        }
    }

    private fun showKeyboard(height: Dp) {
        window.keyboardHeight = height
        composeRule.waitForIdle()
    }

    private fun shownAmount(): SemanticsNodeInteraction =
        composeRule.onNodeWithText("18.50", substring = true, useUnmergedTree = true)

    private fun drawnAmountHeight(): Float = shownAmount().textLayout().multiParagraph.height

    private fun boundsOf(text: String): Rect = window.label(text).fetchSemanticsNode().boundsInRoot

    private fun longestPad(typed: String = "9999999.99"): AddTransactionUiState =
        padWith(*longNames.toTypedArray(), typed = typed)

    private fun assertEveryKeyIsWhole(where: String) {
        ((0..9).map(Int::toString) + "Punto decimal" + "Borrar").forEach { name: String ->
            val key: SemanticsNode = composeRule.onNodeWithContentDescription(name).fetchSemanticsNode()
            assertTrue(key.size.height >= 48, "key $name is ${key.size.height} tall, $where")
            assertEquals(key.size.height, key.boundsInRoot.height.toInt(), "key $name is cut, $where")
            assertTrue(key.boundsInRoot.bottom <= window.frame.boundsInRoot.bottom, "key $name is out, $where")
        }
    }

    private fun assertEveryControlIsInside() {
        val controls: List<SemanticsNode> = composeRule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(controls.size >= 24, "only ${controls.size} controls were found")
        controls.forEach { control: SemanticsNode ->
            assertEquals(control.size.height, control.boundsInRoot.height.toInt(), "${control.config} is cut")
            assertEquals(control.size.width, control.boundsInRoot.width.toInt(), "${control.config} is cut")
        }
    }
}
