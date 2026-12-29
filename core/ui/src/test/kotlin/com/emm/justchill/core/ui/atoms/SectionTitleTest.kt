package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
import com.emm.justchill.core.ui.talkBackNodes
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

private const val SECTION: String = "section"
private const val DAY: String = "Miércoles 23 de septiembre"
private const val LARGEST: String = "S/\u00A09,999,999.99"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class SectionTitleTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a section is one heading with its total`() {
        render(title = "Hoy", total = "S/\u00A030.50")

        section().assert(isHeading())
        assertEquals(1, section().talkBackNodes().size)
    }

    @Test
    fun `the total ends on the column`() {
        render(title = "Hoy", total = "S/\u00A030.50")

        assertEquals(20.dp, boundsOf("Hoy").left)
        assertEquals(340.dp, boundsOf("S/\u00A030.50").right)
    }

    @Test
    fun `a section without a total is its name alone`() {
        render(title = "La app", total = null)

        composeRule.onNodeWithText("La app").assert(isHeading())
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `the largest total is whole with the longest day at font scale 1_3`() {
        render(title = DAY, total = LARGEST)

        listOf(DAY, LARGEST).forEach { words: String ->
            val text: SemanticsNodeInteraction = composeRule.onNodeWithText(words, useUnmergedTree = true)
            assertFalse(text.isTextCut() || text.isWordBroken(), words)
        }
        assertEquals(1, composeRule.onNodeWithText(LARGEST, useUnmergedTree = true).textLayout().lineCount)
    }

    @Test
    @Config(fontScale = 2f)
    fun `the largest total is whole beside a long name at font scale 2`() {
        render(title = "Transferencias", total = LARGEST)

        val total: SemanticsNodeInteraction = composeRule.onNodeWithText(LARGEST, useUnmergedTree = true)
        assertFalse(total.isTextCut())
        assertEquals(1, total.textLayout().lineCount)
        assertEquals(340.dp, boundsOf(LARGEST).right)
    }

    @Test
    fun `a total can be spoken with more words than it shows`() {
        composeRule.setContent {
            EmmTheme { SectionTitle(title = "Diciembre", total = "S/\u00A030.50", spokenTotal = "gastaste treinta") }
        }

        composeRule.onNodeWithText("Diciembre").assert(hasContentDescription("gastaste treinta"))
    }

    private fun section(): SemanticsNodeInteraction = composeRule.onNodeWithTag(SECTION)

    private fun boundsOf(words: String): DpRect =
        composeRule.onNodeWithText(words, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun render(title: String, total: String?) {
        composeRule.setContent {
            EmmTheme { SectionTitle(title = title, total = total, modifier = Modifier.testTag(SECTION)) }
        }
        composeRule.waitForIdle()
    }
}
