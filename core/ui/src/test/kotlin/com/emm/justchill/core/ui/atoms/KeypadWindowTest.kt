package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.textLayout
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val WindowHeight: Dp = 640.dp
private val ShortWindowHeight: Dp = 600.dp
private val BarHeight: Dp = 48.dp

private val KeyNames: List<String> = (0..9).map(Int::toString) + "Punto decimal" + "Borrar"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.3f)
class KeypadWindowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var windowHeight: Dp by mutableStateOf(WindowHeight)

    @Test
    fun `no key leaves a window with three rows of chips`() {
        renderPad()

        KeyNames.forEach { name: String ->
            val key: DpRect = composeRule.onNodeWithContentDescription(name).getUnclippedBoundsInRoot()
            assertTrue(key.top >= 0.dp && key.bottom <= WindowHeight - BarHeight, "$name is at $key")
        }
    }

    @Test
    fun `every key keeps 48dp in that window`() {
        renderPad()

        KeyNames.forEach { name: String ->
            composeRule.onNodeWithContentDescription(name).assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun `the longest amount is whole in that window`() {
        renderPad()

        val amount: SemanticsNodeInteraction =
            composeRule.onNodeWithText("9,999,999.99", substring = true, useUnmergedTree = true)

        assertEquals(1, amount.textLayout().lineCount)
        assertFalse(amount.isTextCut())
    }

    @Test
    fun `the amount is whole while a keyboard shortens the window and as large as before once it closes`() {
        renderPad(text = "18.50")
        val heightBefore: Float = drawnAmountHeight()

        resizeWindowTo(ShortWindowHeight)
        assertFalse(shownAmount().isTextCut())
        assertTrue(drawnAmountHeight() < heightBefore)

        resizeWindowTo(WindowHeight)
        assertEquals(heightBefore, drawnAmountHeight())
    }

    private fun shownAmount(): SemanticsNodeInteraction =
        composeRule.onNodeWithText("18.50", substring = true, useUnmergedTree = true)

    private fun drawnAmountHeight(): Float = shownAmount().textLayout().multiParagraph.height

    private fun resizeWindowTo(height: Dp) {
        windowHeight = height
        composeRule.waitForIdle()
    }

    private fun renderPad(text: String = "9999999.99") {
        composeRule.setContent { EmmTheme { Pad(text = text, modifier = Modifier.height(windowHeight)) } }
        composeRule.waitForIdle()
    }
}

@Composable
private fun Pad(text: String, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = BarHeight),
    ) {
        TwoWayControl(first = "Gasto", second = "Ingreso", selected = "Gasto", onSelect = {}, label = { it })
        TypedAmountLine(typed = TypedAmount(text), modifier = Modifier.weight(1f))
        Chips("Yape", "Hoy", "Nota")
        Chips("Supermercado", "Taxi")
        Chips("Restaurantes", "Ropa")
        Chips("Servicios", "Más")
        Keypad(onKey = {}, modifier = Modifier.heightIn(max = ShortestKeypadHeight))
    }
}

@Composable
private fun Chips(vararg labels: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEach { label: String -> EmmChip(label = label, onClick = {}) }
    }
}
