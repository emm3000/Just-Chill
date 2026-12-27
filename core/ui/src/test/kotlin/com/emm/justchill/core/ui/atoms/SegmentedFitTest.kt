package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class SegmentedFitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `segments share one line while every label fits`() {
        render("Efectivo", "Transferencia")

        assertEquals(segment("Efectivo").top, segment("Transferencia").top)
    }

    @Test
    @Config(fontScale = 2f)
    fun `short labels share one line at the largest font`() {
        render("Gasto", "Ingreso")

        assertEquals(segment("Gasto").top, segment("Ingreso").top)
    }

    @Test
    @Config(fontScale = 2f)
    fun `segments are stacked in order when one label does not fit`() {
        render("Efectivo", "Transferencia")

        assertTrue(segment("Efectivo").bottom <= segment("Transferencia").top)
    }

    @Test
    @Config(fontScale = 2f)
    fun `every label the app gives a segment is whole on one line at the largest font`() {
        val pairs: List<Pair<String, String>> = listOf(
            "Efectivo" to "Transferencia",
            "Mes" to "Tendencias",
            "Ingresos · 12" to "Gastos · 23",
            "Ingresos" to "Gastos",
            "Ingreso" to "Gasto",
        )
        composeRule.setContent {
            EmmTheme {
                Column {
                    pairs.forEach { (first: String, second: String) -> Switch(first, second) }
                }
            }
        }

        pairs.flatMap(Pair<String, String>::toList).forEach { label: String ->
            assertFalse(text(label).isTextCut(), label)
            assertEquals(1, text(label).textLayout().lineCount, label)
        }
    }

    @Test
    @Config(fontScale = 2f)
    fun `a stacked segment is a 48dp target`() {
        render("Efectivo", "Transferencia")

        listOf("Efectivo", "Transferencia").forEach { label: String ->
            composeRule.onNodeWithText(label).assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun `segments on one line are 48dp tall`() {
        render("Gasto", "Ingreso")

        composeRule.onNodeWithText("Gasto").assertHeightIsEqualTo(48.dp)
    }

    @Test
    @Config(fontScale = 2f)
    fun `a label wider than the control breaks between words`() {
        val label: String = "Transferencia a otra cuenta propia"
        render("Efectivo", label)

        assertFalse(text(label).isTextCut() || text(label).isWordBroken())
    }

    private fun segment(label: String): DpRect = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()

    private fun text(label: String): SemanticsNodeInteraction =
        composeRule.onNodeWithText(label, useUnmergedTree = true)

    private fun render(first: String, second: String) {
        composeRule.setContent { EmmTheme { Switch(first, second) } }
    }

    @Composable
    private fun Switch(first: String, second: String) {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            Segmented(
                options = listOf(SegmentOption(first, first), SegmentOption(second, second)),
                selected = first,
                onSelect = {},
            )
        }
    }
}
