package com.emm.justchill.feature.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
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
import com.emm.justchill.core.presentation.format.formatIncome
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmType
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val LONG_NAME: String = "Cuenta sueldo del Banco de Crédito"
private const val SUBTITLE: String = "Tarjeta de crédito · 12 movimientos"
private const val CAPTION: String = "este mes"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccountsRowLayoutTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val sevenDigits: String = formatIncome("1,234,567.00")
    private val rowWidth: Dp = 270.dp

    @Test
    fun `a short name shares the first line with a seven digit amount`() {
        render(title = "BCP")

        assertTrue(boundsOf(sevenDigits).top < boundsOf(SUBTITLE).top)
    }

    @Test
    fun `beside the name the amount ends at the edge of the row`() {
        render(title = "BCP")

        assertEquals(rowWidth, boundsOf(sevenDigits).right)
    }

    @Test
    fun `a name too long for its line leaves the amount below the texts`() {
        render(title = LONG_NAME)

        assertTrue(boundsOf(sevenDigits).top >= boundsOf(SUBTITLE).bottom)
    }

    @Test
    fun `below the texts the amount ends at the edge of the row, never under the icon`() {
        render(title = LONG_NAME)

        assertEquals(rowWidth, boundsOf(sevenDigits).right)
    }

    @Test
    fun `the caption shares the last line with an amount that fits beside it`() {
        render(title = LONG_NAME)

        assertTrue(boundsOf(CAPTION).bottom > boundsOf(sevenDigits).top)
    }

    @Test
    fun `at font scale 1_5 the amount never prints over the caption`() {
        render(title = LONG_NAME, fontScale = 1.5f)

        assertApart(boundsOf(CAPTION), boundsOf(sevenDigits))
    }

    @Test
    fun `at the largest font the amount never prints over the caption`() {
        render(title = "BCP", fontScale = 2f)

        assertApart(boundsOf(CAPTION), boundsOf(sevenDigits))
    }

    private fun assertApart(first: DpRect, second: DpRect) {
        val isBeside: Boolean = first.right <= second.left || second.right <= first.left
        val isStacked: Boolean = first.bottom <= second.top || second.bottom <= first.top
        assertTrue(isBeside || isStacked, "$first and $second intersect")
    }

    private fun boundsOf(text: String): DpRect = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun render(title: String, fontScale: Float = 1f) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = fontScale)) {
                EmmTheme {
                    AccountsRowLayout(
                        icon = { Box(modifier = Modifier.size(20.dp)) },
                        title = { Text(text = title, style = LocalEmmType.current.bodyL) },
                        amount = {
                            Text(text = sevenDigits, style = LocalEmmType.current.amountM, softWrap = false)
                        },
                        subtitle = { Text(text = SUBTITLE, style = LocalEmmType.current.labelM) },
                        caption = { Text(text = CAPTION, style = LocalEmmType.current.labelM) },
                        modifier = Modifier.width(rowWidth),
                    )
                }
            }
        }
    }
}
