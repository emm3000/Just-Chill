package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.talkBackNodes
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

private const val MARK: String = "mark"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class BrandMarkTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors

    @Test
    fun `the line of the mark comes from the edge of the screen`() {
        render(width = 360.dp)

        assertEquals(colors.surface2, mark().colorAt(0.dp, 130.dp))
        assertEquals(colors.surface2, mark().colorAt(150.dp, 130.dp))
        assertEquals(colors.bg, mark().colorAt(0.dp, 100.dp))
    }

    @Test
    fun `the dot of the mark stands apart from its line`() {
        render(width = 360.dp)

        assertEquals(colors.surface2, mark().colorAt(278.dp, 28.dp))
        assertEquals(colors.bg, mark().colorAt(266.dp, 61.dp))
        assertEquals(colors.surface2, mark().colorAt(259.dp, 86.dp))
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-xxhdpi")
    fun `a wider window lengthens the line without growing the mark`() {
        render(width = 640.dp)

        assertEquals(colors.surface2, mark().colorAt(0.dp, 130.dp))
        mark().assertHeightIsEqualTo(148.97.dp)
    }

    @Test
    fun `a larger mark ends where its page says`() {
        render(width = 360.dp, dotSize = 80.dp, endShareOfWidth = 0.94f)

        assertEquals(colors.surface2, mark().colorAt(336.dp, 40.dp))
        assertEquals(colors.surface2, mark().colorAt(261.dp, 40.dp))
        assertEquals(colors.bg, mark().colorAt(341.dp, 40.dp))
        assertEquals(colors.bg, mark().colorAt(256.dp, 40.dp))
        assertEquals(colors.surface2, mark().colorAt(0.dp, 187.dp))
    }

    @Test
    fun `TalkBack does not hear the mark`() {
        render(width = 360.dp)

        assertEquals(emptyList(), mark().talkBackNodes())
    }

    private fun mark(): SemanticsNodeInteraction = composeRule.onNodeWithTag(MARK)

    private fun render(width: Dp, dotSize: Dp = 55.5.dp, endShareOfWidth: Float = 0.85f) {
        composeRule.setContent {
            EmmTheme {
                colors = LocalEmmColors.current
                Box(modifier = Modifier.width(width).background(colors.bg).testTag(MARK)) {
                    BrandMark(color = colors.surface2, dotSize = dotSize, endShareOfWidth = endShareOfWidth)
                }
            }
        }
        composeRule.waitForIdle()
    }
}
