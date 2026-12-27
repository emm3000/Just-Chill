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
    fun `a short name and a seven digit amount share the first line, the amount at the end`() {
        render(title = "BCP")

        assertTrue(boundsOf(sevenDigits).top < boundsOf(SUBTITLE).top)
        assertEquals(rowWidth, boundsOf(sevenDigits).right)
    }

    @Test
    fun `a name too long for its line leaves the amount below the texts, never under the icon`() {
        render(title = LONG_NAME)

        assertTrue(boundsOf(sevenDigits).top >= boundsOf(SUBTITLE).bottom)
        assertEquals(rowWidth, boundsOf(sevenDigits).right)
        assertEquals(boundsOf(LONG_NAME).left, boundsOf(CAPTION).left)
    }

    @Test
    fun `at the largest font a seven digit amount stays clear of what is beside it`() {
        render(title = LONG_NAME, fontScale = 2f)

        assertTrue(boundsOf(sevenDigits).left >= boundsOf(LONG_NAME).left)
        assertTrue(boundsOf(sevenDigits).top >= boundsOf(SUBTITLE).bottom)
    }

    private fun boundsOf(text: String): DpRect = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun render(title: String, fontScale: Float = 1f) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = fontScale)) {
                EmmTheme {
                    AccountsRowLayout(
                        icon = { Box(modifier = Modifier.size(20.dp)) },
                        title = { Text(text = title) },
                        amount = { Text(text = sevenDigits, softWrap = false) },
                        subtitle = { Text(text = SUBTITLE) },
                        caption = { Text(text = CAPTION) },
                        modifier = Modifier.width(rowWidth),
                    )
                }
            }
        }
    }
}
