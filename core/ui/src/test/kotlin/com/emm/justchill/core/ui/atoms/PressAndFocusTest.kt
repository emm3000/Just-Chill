package com.emm.justchill.core.ui.atoms

import android.graphics.drawable.RippleDrawable
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.KeyboardMode
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val LONGER_THAN_A_TAP_MS: Long = 500
private const val LABEL: String = "Gasto"

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class PressAndFocusTest(private val name: String, private val control: @Composable () -> Unit) {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)

    @Test
    fun `a press shows while the finger is down`() {
        render()
        assertFalse(isRipplePressed(), name)

        control().performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_TAP_MS)

        assertTrue(isRipplePressed(), name)
    }

    @Test
    fun `focus from a keyboard draws a ring outside the control`() {
        render()
        val bounds: DpRect = control().getUnclippedBoundsInRoot()
        assertEquals(colors.bg, aboveTheMiddleOf(bounds), name)

        control().performSemanticsAction(SemanticsActions.RequestFocus)
        control().assertIsFocused()

        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            assertEquals(colors.accentInk, aboveTheMiddleOf(bounds), "$name, dark is $dark")
        }
    }

    private fun isRipplePressed(): Boolean {
        val root: RootForTest = checkNotNull(composeRule.onRoot().fetchSemanticsNode().root)
        return (root as ViewRootForTest).view.withDescendants()
            .mapNotNull { view: View -> view.background as? RippleDrawable }
            .any { ripple: RippleDrawable -> android.R.attr.state_pressed in ripple.state }
    }

    private fun View.withDescendants(): List<View> {
        val children: List<View> = if (this is ViewGroup) (0 until childCount).map(::getChildAt) else emptyList()
        return listOf(this) + children.flatMap { child: View -> child.withDescendants() }
    }

    private fun aboveTheMiddleOf(bounds: DpRect): Color =
        composeRule.onRoot().colorAt(x = (bounds.left + bounds.right) / 2, y = bounds.top - 3.5.dp)

    private fun control(): SemanticsNodeInteraction = composeRule.onNodeWithText(LABEL)

    private fun render() {
        composeRule.setContent {
            ControlOnGround(isDark = isDark) {
                colors = LocalEmmColors.current
                CompositionLocalProvider(LocalInputModeManager provides KeyboardMode, content = control)
            }
        }
        composeRule.waitForIdle()
    }

    companion object {

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun controls(): List<Array<Any>> = listOf(
            control("main button") { MainButton(label = LABEL, onClick = {}) },
            control("neutral button") { NeutralButton(label = LABEL, onClick = {}) },
            control("danger button") { DangerButton(label = LABEL, onClick = {}) },
            control("text button") { QuietButton(label = LABEL, onClick = {}) },
            control("chip") { EmmChip(label = LABEL, onClick = {}) },
            control("chosen chip") { EmmChip(label = LABEL, onClick = {}, isSelected = true) },
            control("two-way control") {
                TwoWayControl(first = LABEL, second = "Ingreso", selected = "Ingreso", onSelect = {}, label = { it })
            },
        )

        private fun control(name: String, content: @Composable () -> Unit): Array<Any> = arrayOf(name, content)
    }
}
