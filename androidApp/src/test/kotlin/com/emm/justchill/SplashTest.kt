package com.emm.justchill

import android.content.Context
import android.content.res.TypedArray
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.ContextThemeWrapper
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SplashTest {

    @Test
    @Config(sdk = [28, 31], qualifiers = "+notnight")
    fun `the window is the ground of Noche on a light phone`() {
        assertEquals(NOCHE_GROUND, themeColor(android.R.attr.windowBackground))
    }

    @Test
    @Config(sdk = [28, 31], qualifiers = "+night")
    fun `the window is the ground of Noche on a dark phone`() {
        assertEquals(NOCHE_GROUND, themeColor(android.R.attr.windowBackground))
    }

    @Test
    @Config(sdk = [31], qualifiers = "+notnight")
    fun `the splash of Android 12 has the ground of Noche on a light phone`() {
        assertEquals(NOCHE_GROUND, themeColor(android.R.attr.windowSplashScreenBackground))
    }

    @Test
    @Config(sdk = [31], qualifiers = "+night")
    fun `the splash of Android 12 has the ground of Noche on a dark phone`() {
        assertEquals(NOCHE_GROUND, themeColor(android.R.attr.windowSplashScreenBackground))
    }

    @Test
    @Config(sdk = [28])
    fun `the splash before Android 12 draws the mark in the middle of the window`() {
        val mark: Rect = themeDrawable(android.R.attr.windowSplashscreenContent)
            .paintedPixels(WINDOW_WIDTH, WINDOW_HEIGHT)
            .bounds()

        assertTrue(abs(mark.exactCenterX() - WINDOW_WIDTH / 2f) <= CENTRE_TOLERANCE, "$mark")
        assertTrue(abs(mark.exactCenterY() - WINDOW_HEIGHT / 2f) <= CENTRE_TOLERANCE, "$mark")
    }

    @Test
    @Config(sdk = [31])
    fun `the splash of Android 12 draws the mark at the size of the one before it`() {
        val before: Rect = themeDrawable(android.R.attr.windowSplashscreenContent)
            .paintedPixels(WINDOW_WIDTH, WINDOW_HEIGHT)
            .bounds()
        val since: Rect = themeDrawable(android.R.attr.windowSplashScreenAnimatedIcon)
            .paintedPixels(SPLASH_ICON_SIZE, SPLASH_ICON_SIZE)
            .bounds()

        assertEquals(before.width() to before.height(), since.width() to since.height())
    }

    private fun themeColor(attribute: Int): String =
        themed(attribute) { values: TypedArray -> "#%08X".format(values.getColor(0, Color.TRANSPARENT)) }

    private fun themeDrawable(attribute: Int): Drawable =
        themed(attribute) { values: TypedArray -> checkNotNull(values.getDrawable(0)) }

    private fun <T> themed(attribute: Int, read: (TypedArray) -> T): T {
        val context: Context = ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.Theme_JustChill)
        val values: TypedArray = context.obtainStyledAttributes(intArrayOf(attribute))
        return read(values).also { values.recycle() }
    }

    private companion object {
        const val NOCHE_GROUND: String = "#FF0E0F12"
        const val WINDOW_WIDTH: Int = 411
        const val WINDOW_HEIGHT: Int = 891
        const val SPLASH_ICON_SIZE: Int = 288
        const val CENTRE_TOLERANCE: Float = 1.5f
    }
}
