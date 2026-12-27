package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "+xxhdpi")
class PropertyBlockTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val short: String = "S/\u00A030.00"
    private val sevenDigits: String = "+S/\u00A01,234,567.00"
    private var net: String by mutableStateOf(short)

    @Test
    fun `totals that all fit stay beside their labels`() {
        net = "+S/\u00A045.00"
        renderTotals()

        assertEquals(listOf(false, false), listOf(isUnderLabel("Gastado", short), isUnderLabel("Neto", net)))
    }

    @Test
    fun `one total that does not fit takes the others under their labels`() {
        net = sevenDigits
        renderTotals()

        assertEquals(listOf(true, true), listOf(isUnderLabel("Gastado", short), isUnderLabel("Neto", net)))
    }

    @Test
    fun `the totals go under their labels when one of them grows`() {
        net = "+S/\u00A045.00"
        renderTotals()

        net = sevenDigits

        assertEquals(true, isUnderLabel("Gastado", short))
    }

    @Test
    fun `the totals go back beside their labels when the longest one shrinks`() {
        net = sevenDigits
        renderTotals()

        net = "+S/\u00A045.00"

        assertEquals(false, isUnderLabel("Gastado", short))
    }

    @Test
    fun `a long text goes under its label alone`() {
        net = "Para completar el pago del alquiler de agosto porque el banco demoró"
        renderTotals()

        assertEquals(listOf(false, true), listOf(isUnderLabel("Gastado", short), isUnderLabel("Neto", net)))
    }

    private fun renderTotals() {
        composeRule.setContent {
            EmmTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                    PropertyBlock(modifier = Modifier.requiredWidth(360.dp)) {
                        Total(label = "Gastado", value = short)
                        Total(label = "Neto", value = net)
                    }
                }
            }
        }
    }

    @Composable
    private fun Total(label: String, value: String) {
        PropertyRow(icon = Icons.Outlined.Sell, label = label, column = 24.dp) { PropertyValue(text = value) }
    }

    private fun isUnderLabel(label: String, value: String): Boolean {
        val labelBottom: Dp = boundsOf(label).bottom
        return boundsOf(value).top >= labelBottom
    }

    private fun boundsOf(text: String): DpRect =
        composeRule.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()
}
