package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.emmDarkColors
import com.emm.justchill.core.ui.theme.emmLightColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SHEET: String = "sheet"
private const val ONE_STEP_OF_A_CHANNEL: Float = 1.5f / 255

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class EmmSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)

    @Test
    fun `the scrim is the colour of its theme`() {
        assertEquals(Color(red = 4, green = 5, blue = 7).copy(alpha = 0.72f), emmDarkColors.scrim)
        assertEquals(Color(red = 20, green = 22, blue = 15).copy(alpha = 0.5f), emmLightColors.scrim)
    }

    @Test
    fun `the page behind a sheet goes under the scrim`() {
        render()

        inBothThemes { name: String ->
            val painted: Color = window().colorAt(180.dp, 100.dp)
            assertEquals(colors.scrim.alpha, painted.alpha, absoluteTolerance = ONE_STEP_OF_A_CHANNEL, message = name)
            assertEquals(colors.scrim.red, painted.red, absoluteTolerance = ONE_STEP_OF_A_CHANNEL, message = name)
            assertEquals(colors.scrim.green, painted.green, absoluteTolerance = ONE_STEP_OF_A_CHANNEL, message = name)
            assertEquals(colors.scrim.blue, painted.blue, absoluteTolerance = ONE_STEP_OF_A_CHANNEL, message = name)
        }
    }

    @Test
    fun `a sheet has a 1dp edge across its top`() {
        render()
        val top: Dp = sheetTop()

        inBothThemes { name: String ->
            assertEquals(colors.border, window().colorAt(180.dp, top + 0.5.dp), name)
            assertEquals(colors.bg, window().colorAt(180.dp, top + 1.5.dp), name)
        }
    }

    @Test
    fun `the edge goes down both sides to the bottom`() {
        render()

        inBothThemes { name: String ->
            listOf(0.dp, 359.6.dp).forEach { x: Dp ->
                assertEquals(colors.border, window().colorAt(x, 639.dp), "$name at $x")
            }
            assertEquals(colors.bg, window().colorAt(1.5.dp, 639.dp), name)
        }
    }

    @Test
    fun `the edge is drawn over a row that fills the sheet`() {
        render(rowGround = Color.Red)

        inBothThemes { name: String ->
            assertEquals(Color.Red, window().colorAt(180.dp, 540.dp), name)
            assertEquals(colors.border, window().colorAt(0.dp, 540.dp), name)
            assertEquals(colors.border, window().colorAt(359.6.dp, 540.dp), name)
        }
    }

    private fun inBothThemes(check: (name: String) -> Unit) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            check("dark is $dark")
        }
    }

    private fun sheetTop(): Dp = 640.dp - composeRule.onNodeWithTag(SHEET).getUnclippedBoundsInRoot().height

    private fun window(): SemanticsNodeInteraction = composeRule.onNode(isDialog())

    private fun render(rowGround: Color = Color.Transparent) {
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                colors = LocalEmmColors.current
                EmmSheet(onDismissRequest = {}, modifier = Modifier.testTag(SHEET)) {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp).background(rowGround))
                }
            }
        }
        composeRule.waitForIdle()
    }
}
