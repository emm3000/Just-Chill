package com.emm.justchill

import android.content.Context
import android.content.res.TypedArray
import android.graphics.Color
import android.view.ContextThemeWrapper
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
class WindowBackgroundTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    @Config(qualifiers = "+notnight")
    fun `the window paints the page before the first frame on a phone in light mode`() {
        assertEquals(hex(pageBackground()), hex(windowBackground()))
    }

    @Test
    @Config(qualifiers = "+night")
    fun `the window paints the page before the first frame on a phone in dark mode`() {
        assertEquals(hex(pageBackground()), hex(windowBackground()))
    }

    @Test
    @Config(qualifiers = "+notnight")
    fun `the status bar icons are light before the first frame on a phone in light mode`() {
        val hasDarkIcons: Boolean =
            themed(android.R.attr.windowLightStatusBar) { values: TypedArray -> values.getBoolean(0, true) }

        assertFalse(hasDarkIcons)
    }

    private fun pageBackground(): Int {
        var background: Int = Color.TRANSPARENT
        composeRule.setContent {
            EmmTheme { background = LocalEmmColors.current.bg.toArgb() }
        }
        composeRule.waitForIdle()
        return background
    }

    private fun windowBackground(): Int =
        themed(android.R.attr.windowBackground) { values: TypedArray -> values.getColor(0, Color.TRANSPARENT) }

    private fun <T> themed(attribute: Int, read: (TypedArray) -> T): T {
        val themed: Context = ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.Theme_JustChill)
        return themed.obtainStyledAttributes(intArrayOf(attribute)).use(read)
    }

    private fun hex(color: Int): String = "#%08X".format(color)
}
