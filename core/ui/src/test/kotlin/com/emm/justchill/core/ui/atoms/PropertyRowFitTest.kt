package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.textLayout
import com.emm.justchill.core.ui.theme.EmmTheme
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "+xxhdpi")
class PropertyRowFitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val fontScales: List<Float> = listOf(1f, 1.3f, 2f)
    private var fontScale: Float by mutableFloatStateOf(1f)

    @Test
    fun `a short amount goes under its label only at the largest font`() {
        render { TextRow(value = "S/\u00A030.00") }

        assertEquals(listOf(Beside, Beside, Under), placementsOf { text("S/\u00A030.00") })
    }

    @Test
    fun `a seven digit amount goes under its label only at the largest font`() {
        render { TextRow(value = "+S/\u00A01,234,567.00") }

        assertEquals(listOf(Beside, Beside, Under), placementsOf { text("+S/\u00A01,234,567.00") })
    }

    @Test
    fun `a switch goes under its label as soon as a segment does not fit`() {
        render { TypeSwitchRow() }

        assertEquals(listOf(Beside, Under, Under), placementsOf { firstSegment() })
    }

    @Test
    fun `a text stays beside its label while it takes two lines or fewer`() {
        render { TextRow(value = "12 de agosto de 2026") }

        assertEquals(listOf(Beside, Beside, Under), placementsOf { text("12 de agosto de 2026") })
    }

    @Test
    fun `a text of three lines goes under its label at every font scale`() {
        val note: String = "Para completar el pago del alquiler de agosto porque el banco demoró"
        render { TextRow(value = note) }

        assertEquals(listOf(Under, Under, Under), placementsOf { text(note) })
    }

    @Test
    fun `a tag that would be cut beside its label goes under it`() {
        val name: String = "Mantenimiento del departamento"
        render {
            PropertyRow(icon = Icons.Outlined.Sell, label = "Categoría") {
                CategoryTag(name = name, hue = LocalEmmColors.current.terracotta)
            }
        }

        assertEquals(Under, placementsOf { text(name) }.first())
    }

    @Test
    fun `a field stays beside its label until the largest font`() {
        render {
            PropertyRow(icon = Icons.Outlined.Sell, label = "Nombre") {
                UnderlineTextField(value = "Una nota larga que no entra en el campo", onValueChange = {})
            }
        }

        assertEquals(listOf(Beside, Beside, Under), placementsOf { composeRule.onNode(hasSetTextAction()) })
    }

    @Test
    fun `an error under a field does not move the field`() {
        render {
            PropertyRow(icon = Icons.Outlined.Sell, label = "Nombre") {
                UnderlineTextField(value = "", onValueChange = {}, error = "Escribe un nombre para la cuenta")
            }
        }

        assertEquals(listOf(Beside, Beside, Under), placementsOf { composeRule.onNode(hasSetTextAction()) })
    }

    @Test
    fun `on a page with wide margins a short amount stays beside its label at font scale 1_3`() {
        render { TextRow(value = "S/\u00A030.00", column = 24.dp) }

        fontScale = 1.3f

        assertTrue(leftOf(text("S/\u00A030.00")) > 100.dp)
    }

    @Test
    fun `a switch under its label keeps a gap from it`() {
        render { TypeSwitchRow() }

        fontScale = 1.3f

        val labelBottom: Dp = text("Tipo").getUnclippedBoundsInRoot().bottom
        val switchTop: Dp = firstSegment().getUnclippedBoundsInRoot().top
        assertEquals(4f, (switchTop - labelBottom).value, absoluteTolerance = 0.5f)
    }

    @Test
    fun `a label is whole at every font scale`() {
        val labels: List<String> = listOf("Movimientos", "Tasa de ahorro", "vs 6 meses previos")
        render { Column { labels.forEach { TextRow(label = it, value = "$it: S/ 12") } } }

        fontScales.forEach { scale: Float ->
            fontScale = scale
            labels.forEach { assertFalse(text(it).isTextCut(), "$it at $scale") }
            assertEquals(1, text("Movimientos").textLayout().lineCount, "Movimientos at $scale")
        }
    }

    @Composable
    private fun TextRow(value: String, label: String = "Neto", column: Dp = 16.dp) {
        PropertyRow(icon = Icons.Outlined.Sell, label = label, column = column) { PropertyValue(text = value) }
    }

    @Composable
    private fun TypeSwitchRow() {
        PropertySwitchRow(
            icon = Icons.Outlined.Sell,
            label = "Tipo",
            options = listOf(SegmentOption("spend", "Gasto"), SegmentOption("income", "Ingreso")),
            selected = "spend",
            onSelect = {},
        )
    }

    private fun placementsOf(value: () -> SemanticsNodeInteraction): List<Placement> = fontScales.map { scale: Float ->
        fontScale = scale
        if (leftOf(value()) > 100.dp) Beside else Under
    }

    private fun leftOf(node: SemanticsNodeInteraction): Dp =
        node.getUnclippedBoundsInRoot().left - composeRule.onNodeWithText("Fin").getUnclippedBoundsInRoot().left

    private fun text(text: String): SemanticsNodeInteraction = composeRule.onNodeWithText(text, useUnmergedTree = true)

    private fun firstSegment(): SemanticsNodeInteraction = composeRule.onNodeWithContentDescription("Tipo: Gasto")

    private fun render(content: @Composable () -> Unit) {
        composeRule.setContent {
            EmmTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Column(modifier = Modifier.requiredWidth(360.dp)) {
                        content()
                        PropertyValue(text = "Fin")
                    }
                }
            }
        }
    }

    private enum class Placement { Beside, Under }

    private companion object {
        val Beside: Placement = Placement.Beside
        val Under: Placement = Placement.Under
    }
}
