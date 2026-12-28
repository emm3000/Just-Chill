package com.emm.justchill.feature.transaction.capture

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertTrue

@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w1000dp-h1000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CapturePageWindowEdgesTest(private val width: Int, private val height: Int, private val fontScale: Float) {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the save button sits whole inside the window`() {
        composeRule.showEditor(width, height, fontScale)

        val frame: DpRect = composeRule.onNodeWithTag(EDITOR_FRAME_TAG).getBoundsInRoot()
        val cta: DpRect = composeRule.onNodeWithText("Guardar cambios").assertIsDisplayed().getBoundsInRoot()

        assertTrue(cta.bottom <= frame.bottom, "CTA bottom ${cta.bottom} past frame bottom ${frame.bottom}")
    }

    @Test
    fun `the amount keeps the height of a 32sp line`() {
        var shortest: Dp = 0.dp
        composeRule.showEditor(width, height, fontScale) { _, density ->
            shortest = with(density) { 32.sp.toDp() } * LINE_BOX_EM
        }

        val amount: DpRect = composeRule.onNodeWithContentDescription("Gasto de S/\u00A080.00").getBoundsInRoot()

        assertTrue(amount.bottom - amount.top >= shortest, "the amount holds ${amount.bottom - amount.top}")
    }

    @Test
    fun `every key keeps a full touch target`() {
        composeRule.showEditor(width, height, fontScale)

        KEY_LABELS.forEach { label: String ->
            val key: DpRect = composeRule.onNode(hasText(label) or hasContentDescription(label)).getBoundsInRoot()
            assertTrue(key.right - key.left >= TOUCH_TARGET, "key $label is ${key.right - key.left} wide")
            assertTrue(key.bottom - key.top >= TOUCH_TARGET, "key $label is ${key.bottom - key.top} tall")
        }
    }

    @Test
    fun `both type segments keep a full touch target`() {
        composeRule.showEditor(width, height, fontScale)

        TYPE_SEGMENTS.forEach { label: String ->
            val segment: DpRect = composeRule.onNodeWithContentDescription("Tipo: $label").getUnclippedBoundsInRoot()
            val segmentWidth: Dp = segment.right - segment.left
            val segmentHeight: Dp = segment.bottom - segment.top
            assertTrue(segmentWidth >= TOUCH_TARGET, "segment $label is $segmentWidth wide")
            assertTrue(segmentHeight >= TOUCH_TARGET, "segment $label is $segmentHeight tall")
        }
    }

    companion object {
        private val TOUCH_TARGET: Dp = 48.dp
        private const val LINE_BOX_EM: Float = 1.2f
        private val KEY_LABELS: List<String> =
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "00", "0", "Borrar")
        private val TYPE_SEGMENTS: List<String> = listOf("Ingreso", "Gasto")

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}x{1} at font scale {2}")
        fun cells(): List<Array<Any>> = EDITOR_WINDOWS.flatMap { (width, height) ->
            listOf(1f, 1.3f, 2f).map { scale -> arrayOf<Any>(width, height, scale) }
        }
    }
}
