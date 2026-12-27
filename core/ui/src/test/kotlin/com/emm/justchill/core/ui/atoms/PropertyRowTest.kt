package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PropertyRowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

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
    fun `at the largest font the label and a seven digit amount are whole`() {
        render(fontScale = 2f) {
            PropertyRow(icon = Icons.Outlined.Sell, label = "Categoría") { PropertyValue(text = "+S/ 1,234,567.00") }
        }

        assertFalse(composeRule.onNodeWithText("Categoría", useUnmergedTree = true).isTextCut())
        assertFalse(composeRule.onNodeWithText("+S/ 1,234,567.00", useUnmergedTree = true).isTextCut())
    }

    @Test
    fun `at the largest font the value goes under its label`() {
        render(fontScale = 2f) {
            PropertyRow(icon = Icons.Outlined.Sell, label = "Neto") { PropertyValue(text = "S/ 12") }
        }

        assertEquals(16f, leftOf("S/ 12"))
    }

    @Test
    fun `a two value row says its label, each value and which one is on`() {
        val picked: MutableList<String> = mutableListOf()
        render {
            PropertySwitchRow(
                icon = Icons.Outlined.Sell,
                label = "Tipo",
                options = listOf(SegmentOption("spend", "Gasto"), SegmentOption("income", "Ingreso")),
                selected = "spend",
                onSelect = { value: String -> picked += value },
            )
        }

        composeRule.onNodeWithContentDescription("Tipo: Gasto").assertIsSelected().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Tipo: Ingreso").assertIsNotSelected().performClick()

        assertEquals(listOf("income"), picked)
    }

    @Composable
    private fun ActingRow() {
        PropertyRow(
            icon = Icons.Outlined.Sell,
            label = "Cuenta",
            onClick = {},
            onClickLabel = "Cambiar cuenta",
        ) {
            PropertyValue(text = "Yape")
        }
    }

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
