package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.presentation.format.formatIncome
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.talkBackNodes
import com.emm.justchill.core.ui.textLayout
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PropertyRowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val sevenDigits: String = formatIncome("1,234,567.00")

    @Test
    fun `a row that acts is one 48dp target that says its label, value and action`() {
        render { ActingRow() }

        composeRule.onNode(hasClickAction())
            .assertHeightIsAtLeast(48.dp)
            .assertTextEquals("Cuenta", "Yape")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(
                SemanticsMatcher("says Cambiar cuenta") { node ->
                    node.config[SemanticsActions.OnClick].label == "Cambiar cuenta"
                },
            )
    }

    @Test
    fun `a disabled row is still announced as a button`() {
        render { ActingRow(enabled = false) }

        composeRule.onNode(hasClickAction())
            .assertIsNotEnabled()
            .assertHeightIsAtLeast(48.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    @Test
    fun `a disabled row steps its label down`() {
        var disabledLabel: Color = Color.Unspecified
        render {
            disabledLabel = LocalEmmColors.current.textTertiary
            ActingRow(enabled = false)
        }

        val label: TextLayoutResult = composeRule.onNodeWithText("Cuenta", useUnmergedTree = true).textLayout()
        assertEquals(disabledLabel, label.layoutInput.style.color)
    }

    @Test
    fun `a row that only informs is read as one item`() {
        render { PropertyRow(icon = Icons.Outlined.Sell, label = "Neto") { PropertyValue(text = "S/ 12") } }

        composeRule.onNodeWithText("Neto").assertTextEquals("Neto", "S/ 12")
    }

    @Test
    fun `values share one column whatever the length of their labels`() {
        render {
            Column {
                PropertyRow(icon = Icons.Outlined.Sell, label = "Neto") { PropertyValue(text = "first") }
                PropertyRow(icon = Icons.Outlined.Sell, label = "Categoría") { PropertyValue(text = "second") }
            }
        }

        assertEquals(leftOf("first"), leftOf("second"))
    }

    @Test
    fun `a label that fills its column stays 8dp away from the value`() {
        render {
            PropertyRow(
                icon = Icons.Outlined.Sell,
                label = "Total de ingresos del mes",
            ) { PropertyValue(text = "S/ 12") }
        }

        assertTrue(leftOf("S/ 12") - rightOf("Total de ingresos del mes") >= 8f)
    }

    @Test
    fun `a value that only fits without the gap goes under its label`() {
        render {
            PropertyRow(icon = Icons.Outlined.Sell, label = "Neto") {
                PropertyValue(text = "S/ 12", modifier = Modifier.width(200.dp))
            }
        }

        assertEquals(16f, leftOf("S/ 12"))
    }

    @Test
    fun `at the largest font the label and a seven digit amount are whole`() {
        render(fontScale = 2f) {
            PropertyRow(icon = Icons.Outlined.Sell, label = "Categoría") { PropertyValue(text = sevenDigits) }
        }

        assertEquals(listOf(1, 1), listOf(lineCountOf("Categoría"), lineCountOf(sevenDigits)))
        assertFalse(composeRule.onNodeWithText("Categoría", useUnmergedTree = true).isTextCut())
        assertFalse(composeRule.onNodeWithText(sevenDigits, useUnmergedTree = true).isTextCut())
    }

    @Test
    fun `at the largest font a value that fits stays beside its label`() {
        render(fontScale = 2f) {
            PropertyRow(icon = Icons.Outlined.Sell, label = "Neto") { PropertyValue(text = "S/ 12") }
        }

        assertEquals(244f, leftOf("S/ 12"))
    }

    @Test
    fun `at font scale 1_3 both labels of a two value row are whole on one line`() {
        render(fontScale = 1.3f) { TypeSwitchRow() }

        assertEquals(listOf(1, 1), listOf(lineCountOf("Gasto"), lineCountOf("Ingreso")))
        assertFalse(composeRule.onNodeWithText("Gasto", useUnmergedTree = true).isTextCut())
        assertFalse(composeRule.onNodeWithText("Ingreso", useUnmergedTree = true).isTextCut())
    }

    @Test
    fun `at font scale 1_3 a seven digit amount is whole on one line`() {
        render(fontScale = 1.3f) {
            PropertyRow(icon = Icons.Outlined.Sell, label = "Neto") { PropertyValue(text = sevenDigits) }
        }

        assertEquals(1, lineCountOf(sevenDigits))
        assertFalse(composeRule.onNodeWithText(sevenDigits, useUnmergedTree = true).isTextCut())
    }

    @Test
    fun `a two value row says its label, each value and which one is on`() {
        val picked: MutableList<String> = mutableListOf()
        render {
            TypeSwitchRow(onSelect = { value: String -> picked += value })
        }

        composeRule.onNodeWithContentDescription("Tipo: Gasto").assertIsSelected().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Tipo: Ingreso").assertIsNotSelected().performClick()

        assertEquals(listOf("income"), picked)
    }

    @Test
    fun `a segment gives TalkBack its value once`() {
        render { TypeSwitchRow() }

        val textNodes: List<Int> = composeRule.onNodeWithText("Gasto", useUnmergedTree = true).talkBackNodes()

        assertEquals(emptyList(), textNodes)
    }

    @Test
    fun `a two value row does not stop TalkBack on its bare label`() {
        render { TypeSwitchRow() }

        val labelNodes: List<Int> = composeRule.onNodeWithText("Tipo", useUnmergedTree = true).talkBackNodes()
        val segmentNodes: List<Int> = composeRule.onNodeWithContentDescription("Tipo: Gasto").talkBackNodes()

        assertEquals(emptyList(), labelNodes)
        assertTrue(segmentNodes.isNotEmpty())
    }

    @Composable
    private fun TypeSwitchRow(onSelect: (String) -> Unit = {}) {
        PropertySwitchRow(
            icon = Icons.Outlined.Sell,
            label = "Tipo",
            options = listOf(SegmentOption("spend", "Gasto"), SegmentOption("income", "Ingreso")),
            selected = "spend",
            onSelect = onSelect,
        )
    }

    private fun lineCountOf(text: String): Int =
        composeRule.onNodeWithText(text, useUnmergedTree = true).textLayout().lineCount

    @Composable
    private fun ActingRow(enabled: Boolean = true) {
        PropertyRow(
            icon = Icons.Outlined.Sell,
            label = "Cuenta",
            action = LabeledAction(label = "Cambiar cuenta", onClick = {}),
            enabled = enabled,
        ) {
            PropertyValue(text = "Yape")
        }
    }

    private fun rightOf(text: String): Float =
        composeRule.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot().right.value

    private fun leftOf(text: String): Float =
        composeRule.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot().left.value

    private fun render(fontScale: Float = 1f, content: @Composable () -> Unit) {
        composeRule.setContent {
            EmmTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Column(modifier = Modifier.width(360.dp)) { content() }
                }
            }
        }
    }
}
