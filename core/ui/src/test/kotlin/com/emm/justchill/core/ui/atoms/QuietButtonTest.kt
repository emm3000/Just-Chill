package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.hasPixelOf
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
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

private const val LEAVE: String = "Ahora no"
private const val LONG: String = "Leer la política completa de privacidad"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class QuietButtonTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var tone: QuietButtonTone by mutableStateOf(QuietButtonTone.Neutral)
    private var isEnabled: Boolean by mutableStateOf(true)

    @Test
    fun `a text button is 52dp tall`() {
        render()

        button().assertHeightIsEqualTo(52.dp)
    }

    @Test
    fun `the shortest label still leaves 48dp to press`() {
        render(label = "Sí")

        button("Sí").assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun `a text button that deletes is written in danger in both themes`() {
        tone = QuietButtonTone.Danger
        render()

        assertWrittenIn(EmmColors::danger)
    }

    @Test
    fun `a text button is written in textPrimary in both themes`() {
        render()

        assertWrittenIn(EmmColors::textPrimary)
    }

    @Test
    fun `a disabled text button steps its label down`() {
        isEnabled = false
        render()

        assertWrittenIn(EmmColors::textSecondary)
    }

    @Test
    fun `a disabled text button has no ground`() {
        isEnabled = false
        render()

        assertEquals(colors.bg, button().colorAt(24.dp, 6.dp))
    }

    @Test
    fun `a disabled text button tells TalkBack that it is disabled`() {
        isEnabled = false
        render()

        button().assertIsNotEnabled()
        button().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    @Test
    fun `a text button that stands under a paragraph can be underlined`() {
        render(isUnderlined = true)

        val decoration: TextDecoration? = text(LEAVE).textLayout().layoutInput.style.textDecoration
        assertEquals(TextDecoration.Underline, decoration)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a long label is whole at font scale 1_3`() {
        render(label = LONG)

        assertTrue(text(LONG).textLayout().lineCount > 1)
        assertFalse(text(LONG).isTextCut() || text(LONG).isWordBroken())
    }

    private fun assertWrittenIn(ink: (EmmColors) -> Color) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            assertTrue(button().hasPixelOf(ink(colors)), "dark is $dark")
        }
    }

    private fun button(label: String = LEAVE): SemanticsNodeInteraction = composeRule.onNodeWithText(label)

    private fun text(label: String): SemanticsNodeInteraction =
        composeRule.onNodeWithText(label, useUnmergedTree = true)

    private fun render(label: String = LEAVE, isUnderlined: Boolean = false) {
        composeRule.setContent {
            ControlOnGround(isDark = isDark) {
                colors = LocalEmmColors.current
                QuietButton(
                    label = label,
                    onClick = {},
                    tone = tone,
                    isEnabled = isEnabled,
                    isUnderlined = isUnderlined,
                )
            }
        }
        composeRule.waitForIdle()
    }
}
