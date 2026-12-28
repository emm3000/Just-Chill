package com.emm.justchill.core.ui.atoms

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
import com.emm.justchill.core.ui.textLayout
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val ASK: String = "Pedirle la plata"
private const val PAID: String = "Me pagó"
private const val PAID_ALL: String = "Me pagó todo"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class ButtonPairTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `two buttons whose labels fit share one line`() {
        render(ASK, PAID)

        assertEquals(boundsOf(ASK).top, boundsOf(PAID).top)
        assertEquals(1, text(ASK).textLayout().lineCount)
    }

    @Test
    fun `two buttons on one line fill it 8dp apart`() {
        render(ASK, PAID)

        assertEquals(20.dp, boundsOf(ASK).left)
        assertEquals(8f, (boundsOf(PAID).left - boundsOf(ASK).right).value, absoluteTolerance = 0.5f)
        assertEquals(340f, boundsOf(PAID).right.value, absoluteTolerance = 0.5f)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `two buttons go one under the other when a label does not fit`() {
        render(ASK, PAID_ALL)

        assertEquals(8f, (boundsOf(PAID_ALL).top - boundsOf(ASK).bottom).value, absoluteTolerance = 0.5f)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a button under another takes the whole line`() {
        render(ASK, PAID_ALL)

        listOf(ASK, PAID_ALL).forEach { label: String -> assertEquals(320.dp, boundsOf(label).width, label) }
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `two buttons share one line at font scale 1_3 while both labels fit`() {
        render(ASK, PAID)

        assertEquals(boundsOf(ASK).top, boundsOf(PAID).top)
        assertFalse(text(ASK).isTextCut())
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every label is whole at font scale 1_3`() {
        val long: String = "Mandarle un recordatorio por mensaje"
        render(long, PAID)

        listOf(long, PAID).forEach { label: String ->
            assertFalse(text(label).isTextCut() || text(label).isWordBroken(), label)
        }
        assertTrue(boundsOf(long).bottom <= boundsOf(PAID).top)
    }

    private fun boundsOf(label: String): DpRect = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()

    private fun text(label: String): SemanticsNodeInteraction =
        composeRule.onNodeWithText(label, useUnmergedTree = true)

    private fun render(first: String, second: String) {
        composeRule.setContent {
            ControlOnGround {
                ButtonPair(
                    first = { MainButton(label = first, onClick = {}) },
                    second = { NeutralButton(label = second, onClick = {}) },
                )
            }
        }
    }
}
