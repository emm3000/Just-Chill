package com.emm.justchill

import android.app.Activity
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import com.emm.justchill.core.preferences.ThemePreference
import com.emm.justchill.core.presentation.theme.ThemeChoice
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.fakes.RoboSplashScreen
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SplashTest {

    @get:Rule
    val graph = InstalledGraphRule()

    @Test
    @Config(sdk = [28, 31], qualifiers = "+notnight")
    fun `the window of the manifest is the ground of Noche on a light phone`() {
        assertEquals(NOCHE_GROUND, manifestWindow())
    }

    @Test
    @Config(sdk = [28, 31], qualifiers = "+night")
    fun `the window of the manifest is the ground of Noche on a dark phone`() {
        assertEquals(NOCHE_GROUND, manifestWindow())
    }

    @Test
    @Config(sdk = [31, 35], qualifiers = "+notnight")
    fun `the next splash since Android 12 is the theme chosen on a light phone`() {
        assertEquals(NOCHE_GROUND, nextSplashGround(ThemeChoice.Dark))
        assertEquals(LIGHT_GROUND, nextSplashGround(ThemeChoice.Light))
        assertEquals(LIGHT_GROUND, nextSplashGround(ThemeChoice.Phone))
    }

    @Test
    @Config(sdk = [31, 35], qualifiers = "+night")
    fun `the next splash since Android 12 is the theme chosen on a dark phone`() {
        assertEquals(NOCHE_GROUND, nextSplashGround(ThemeChoice.Dark))
        assertEquals(LIGHT_GROUND, nextSplashGround(ThemeChoice.Light))
        assertEquals(NOCHE_GROUND, nextSplashGround(ThemeChoice.Phone))
    }

    @Test
    @Config(sdk = [31, 35])
    fun `the app asks for the splash of the theme chosen when it opens and at each change`() {
        graph.host.get<ThemePreference>().choose(ThemeChoice.Light)

        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(R.style.Theme_JustChill_Light, controller.get().nextSplashTheme())

            graph.host.get<ThemePreference>().choose(ThemeChoice.Phone)
            shadowOf(Looper.getMainLooper()).idle()

            assertEquals(R.style.Theme_JustChill_Phone, controller.get().nextSplashTheme())
        }
    }

    @Test
    @Config(sdk = [28])
    fun `the splash before Android 12 draws the mark in the middle of the window`() {
        val mark: Rect = attribute(splashBeforeAndroid12()).drawable()
            .paintedPixels(WINDOW_WIDTH, WINDOW_HEIGHT)
            .bounds()

        assertTrue(abs(mark.exactCenterX() - WINDOW_WIDTH / 2f) <= CENTRE_TOLERANCE, "$mark")
        assertTrue(abs(mark.exactCenterY() - WINDOW_HEIGHT / 2f) <= CENTRE_TOLERANCE, "$mark")
    }

    @Test
    @Config(sdk = [31])
    fun `the splash of Android 12 draws the mark at the size of the one before it`() {
        val before: Rect = attribute(splashBeforeAndroid12()).drawable()
            .paintedPixels(WINDOW_WIDTH, WINDOW_HEIGHT)
            .bounds()

        for (theme: Int in listOf(R.style.Theme_JustChill, R.style.Theme_JustChill_Light)) {
            val since: Rect = ThemedAttribute(theme, android.R.attr.windowSplashScreenAnimatedIcon).drawable()
                .paintedPixels(SPLASH_ICON_SIZE, SPLASH_ICON_SIZE)
                .bounds()

            assertEquals(before.width() to before.height(), since.width() to since.height())
        }
    }

    @Test
    @Config(sdk = [31])
    fun `the mark can be seen on the ground of its splash`() {
        for (theme: Int in listOf(R.style.Theme_JustChill, R.style.Theme_JustChill_Light)) {
            val ground: Int =
                Color.parseColor(ThemedAttribute(theme, android.R.attr.windowSplashScreenBackground).color())
            val bitmap: Bitmap =
                ThemedAttribute(theme, android.R.attr.windowSplashScreenAnimatedIcon).drawable()
                    .toBitmap(SPLASH_ICON_SIZE, SPLASH_ICON_SIZE)
            val mark: Int = bitmap.getPixel(HEAD_X, HEAD_Y)

            assertTrue(ColorUtils.calculateContrast(mark, ground) >= READABLE_DRAWING, "#%08X".format(mark))
        }
    }

    private fun nextSplashGround(choice: ThemeChoice): String {
        val theme: Int = Robolectric.buildActivity(ComponentActivity::class.java).create().use { controller ->
            controller.get().showNextSplashIn(choice)
            controller.get().nextSplashTheme()
        }
        return ThemedAttribute(theme, android.R.attr.windowSplashScreenBackground).color()
    }

    private fun Activity.nextSplashTheme(): Int = (splashScreen as RoboSplashScreen).splashScreenTheme

    private fun manifestWindow(): String = attribute(android.R.attr.windowBackground).color()

    private fun splashBeforeAndroid12(): Int =
        Resources.getSystem().getIdentifier("windowSplashscreenContent", "attr", "android")

    private fun attribute(attribute: Int): ThemedAttribute =
        ThemedAttribute(RuntimeEnvironment.getApplication().applicationInfo.theme, attribute)

    private companion object {
        const val NOCHE_GROUND: String = "#FF0E0F12"
        const val LIGHT_GROUND: String = "#FFF3F4EE"
        const val READABLE_DRAWING: Double = 3.0
        const val HEAD_X: Int = 185
        const val HEAD_Y: Int = 123
        const val WINDOW_WIDTH: Int = 411
        const val WINDOW_HEIGHT: Int = 891
        const val SPLASH_ICON_SIZE: Int = 288
        const val CENTRE_TOLERANCE: Float = 1.5f
    }
}
