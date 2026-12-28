package com.emm.justchill

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class WindowBackgroundTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var isDark: Boolean by mutableStateOf(true)
    private var page: String = ""

    @Test
    @Config(qualifiers = "+notnight")
    fun `each window repeats the ground of its page on a light phone`() {
        assertWindowsRepeatTheirPage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun `each window repeats the ground of its page on a dark phone`() {
        assertWindowsRepeatTheirPage()
    }

    @Test
    @Config(sdk = [28, 35])
    fun `the bar icons of each window can be read on its ground`() {
        for (attribute: Int in listOf(android.R.attr.windowLightStatusBar, android.R.attr.windowLightNavigationBar)) {
            assertEquals(false, ThemedAttribute(windowTheme(isDark = true), attribute).boolean())
            assertEquals(true, ThemedAttribute(windowTheme(isDark = false), attribute).boolean())
        }
    }

    private fun assertWindowsRepeatTheirPage() {
        composeRule.setContent {
            EmmTheme(isDark = isDark) { page = "#%08X".format(LocalEmmColors.current.bg.toArgb()) }
        }
        for (isPageDark: Boolean in listOf(true, false)) {
            isDark = isPageDark
            composeRule.waitForIdle()

            val window: String = ThemedAttribute(windowTheme(isPageDark), android.R.attr.windowBackground).color()
            assertEquals(page, window, "dark is $isPageDark")
        }
    }
}
