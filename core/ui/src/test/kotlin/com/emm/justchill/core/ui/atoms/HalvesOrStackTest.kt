package com.emm.justchill.core.ui.atoms

import androidx.compose.material3.Text
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
import com.emm.justchill.core.ui.textLayout
import com.emm.justchill.core.ui.theme.LocalEmmType
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val SMALL: String = "S/\u00A018.00"
private const val LARGEST: String = "+S/\u00A09,999,999.99"
private const val WORDS: String = "Lo que tienes ahora en este teléfono"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class HalvesOrStackTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `two amounts that fit take half each`() {
        render(SMALL, LARGEST)

        assertEquals(20.dp, boundsOf(SMALL).left)
        assertEquals(188.dp, boundsOf(LARGEST).left)
        assertEquals(boundsOf(SMALL).top, boundsOf(LARGEST).top)
        assertFalse(text(LARGEST).isTextCut())
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `an amount wider than a half goes under the other, whole`() {
        render(SMALL, LARGEST)

        assertEquals(boundsOf(SMALL).left, boundsOf(LARGEST).left)
        assertEquals(8f, (boundsOf(LARGEST).top - boundsOf(SMALL).bottom).value, absoluteTolerance = 0.5f)
        assertFalse(text(LARGEST).isTextCut())
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `several words wrap in their half and both halves are as tall`() {
        render(SMALL, WORDS)

        assertTrue(text(WORDS).textLayout().lineCount > 1)
        assertFalse(text(WORDS).isTextCut() || text(WORDS).isWordBroken())
        assertEquals(boundsOf(SMALL).top, boundsOf(WORDS).top)
        assertEquals(boundsOf(WORDS).height, boundsOf(SMALL).height)
    }

    private fun text(words: String): SemanticsNodeInteraction = composeRule.onNodeWithText(words)

    private fun boundsOf(words: String): DpRect = text(words).getUnclippedBoundsInRoot()

    private fun render(first: String, second: String) {
        composeRule.setContent {
            ControlOnGround {
                HalvesOrStack(columnGap = 16.dp, rowGap = 8.dp) {
                    Text(text = first, style = LocalEmmType.current.amountM)
                    Text(text = second, style = LocalEmmType.current.amountM)
                }
            }
        }
        composeRule.waitForIdle()
    }
}
