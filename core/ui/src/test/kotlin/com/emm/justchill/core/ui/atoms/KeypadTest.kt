package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.amount.KeypadKey.DeleteAll
import com.emm.justchill.core.presentation.amount.KeypadKey.DeleteLast
import com.emm.justchill.core.presentation.amount.KeypadKey.Digit
import com.emm.justchill.core.presentation.amount.KeypadKey.Point
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.KeyboardMode
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.hasPixelOf
import com.emm.justchill.core.ui.isTextCut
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

private const val POINT: String = "Punto decimal"
private const val DELETE: String = "Borrar"

private val DigitNames: List<String> = (0..9).map(Int::toString)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class KeypadTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var keys: List<KeypadKey> = emptyList()

    @Test
    fun `each digit writes itself`() {
        render()

        DigitNames.forEach { name: String -> key(name).performClick() }

        assertEquals((0..9).map(KeypadKey::Digit), keys)
    }

    @Test
    fun `the point writes a point`() {
        render()

        key(POINT).performClick()

        assertEquals(listOf<KeypadKey>(Point), keys)
    }

    @Test
    fun `a tap on delete takes one character away`() {
        render()

        key(DELETE).performTouchInput { click() }

        assertEquals(listOf<KeypadKey>(DeleteLast), keys)
    }

    @Test
    fun `a long press on delete takes everything away`() {
        render()

        key(DELETE).performTouchInput { longClick() }

        assertEquals(listOf<KeypadKey>(DeleteAll), keys)
    }

    @Test
    fun `the long press on delete has a name`() {
        render()

        val label: String? = key(DELETE).fetchSemanticsNode().config[SemanticsActions.OnLongClick].label

        assertEquals("Borrar todo", label)
    }

    @Test
    fun `each key is a button`() {
        render()

        (DigitNames + POINT + DELETE).forEach { name: String ->
            key(name).assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        }
    }

    @Test
    fun `without a point its place holds nothing to press`() {
        render(hasPoint = false)

        composeRule.onAllNodes(hasClickAction()).assertCountEquals(11)
        key(POINT).assertDoesNotExist()
        composeRule.onNodeWithText(".", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `with a point there are twelve keys to press`() {
        render()

        composeRule.onAllNodes(hasClickAction()).assertCountEquals(12)
        key(POINT).assertExists()
    }

    @Test
    fun `the zero stays in the middle without a point`() {
        render(hasPoint = false)

        assertEquals(boundsOf("8").left, boundsOf("0").left)
    }

    @Test
    fun `a key that is off writes nothing`() {
        render(isEnabled = false)

        (DigitNames + POINT + DELETE).forEach { name: String ->
            key(name).assertIsNotEnabled()
            key(name).performTouchInput { click() }
        }

        assertEquals(emptyList(), keys)
    }

    @Test
    fun `a key that is off is written in textSecondary in both themes`() {
        render(isEnabled = false)

        inBothThemes { assertTrue(key("8").hasPixelOf(colors.textSecondary)) }
    }

    @Test
    fun `a key is written in textPrimary in both themes`() {
        render()

        inBothThemes { assertTrue(key("8").hasPixelOf(colors.textPrimary)) }
    }

    @Test
    fun `a key is 56dp tall when there is room`() {
        render(maxHeight = 224.dp)

        (DigitNames + POINT + DELETE).forEach { name: String -> key(name).assertHeightIsEqualTo(56.dp) }
    }

    @Test
    fun `every key is 48dp tall at the shortest height of the pad`() {
        render(maxHeight = ShortestKeypadHeight)

        (DigitNames + POINT + DELETE).forEach { name: String ->
            key(name).assertHeightIsEqualTo(48.dp)
            key(name).assertWidthIsAtLeast(48.dp)
        }
    }

    @Test
    fun `no gap between two keys swallows a tap`() {
        render()

        assertEquals(boundsOf("1").right, boundsOf("2").left)
        assertEquals(boundsOf("1").bottom, boundsOf("4").top)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `no digit is cut on the shortest keys at font scale 1_3`() {
        render(maxHeight = ShortestKeypadHeight)

        DigitNames.forEach { name: String ->
            assertFalse(composeRule.onNodeWithText(name, useUnmergedTree = true).isTextCut(), name)
        }
    }

    @Test
    fun `focus from a keyboard draws a ring around the key in both themes`() {
        render()
        val bounds: DpRect = boundsOf("5")

        key("5").performSemanticsAction(SemanticsActions.RequestFocus)

        inBothThemes {
            val middle: Dp = (bounds.left + bounds.right) / 2
            assertEquals(colors.accentInk, composeRule.onRoot().colorAt(middle, bounds.top - 3.5.dp))
        }
    }

    private fun inBothThemes(check: () -> Unit) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            check()
        }
    }

    private fun key(name: String): SemanticsNodeInteraction = composeRule.onNodeWithContentDescription(name)

    private fun boundsOf(name: String): DpRect = key(name).getUnclippedBoundsInRoot()

    private fun render(hasPoint: Boolean = true, isEnabled: Boolean = true, maxHeight: Dp = Dp.Infinity) {
        composeRule.setContent {
            ControlOnGround(isDark = isDark) {
                colors = LocalEmmColors.current
                CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) {
                    Box(modifier = Modifier.heightIn(max = maxHeight)) {
                        Keypad(onKey = { keys += it }, hasPoint = hasPoint, isEnabled = isEnabled)
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }
}
