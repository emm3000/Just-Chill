package com.emm.justchill

import android.graphics.Point
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LauncherIconTest {

    @Test
    fun `the launcher icon keeps the mark inside the circle every mask shows`() {
        assertMarkInSafeZone(launcherIcon(R.mipmap.ic_launcher).foreground)
    }

    @Test
    fun `the round icon keeps the mark inside the circle every mask shows`() {
        assertMarkInSafeZone(launcherIcon(R.mipmap.ic_launcher_round).foreground)
    }

    @Test
    fun `the themed icon keeps the mark inside the circle every mask shows`() {
        assertMarkInSafeZone(assertNotNull(launcherIcon(R.mipmap.ic_launcher).monochrome))
    }

    @Test
    fun `the round themed icon keeps the mark inside the circle every mask shows`() {
        assertMarkInSafeZone(assertNotNull(launcherIcon(R.mipmap.ic_launcher_round).monochrome))
    }

    @Test
    fun `the launcher icon has the ground of Noche`() {
        assertEquals(NOCHE_GROUND, ground(R.mipmap.ic_launcher))
    }

    @Test
    fun `the round icon has the ground of Noche`() {
        assertEquals(NOCHE_GROUND, ground(R.mipmap.ic_launcher_round))
    }

    @Test
    fun `every shortcut keeps its drawing inside the circle every mask shows`() {
        for (icon: Int in shortcutIcons()) assertMarkInSafeZone(launcherIcon(icon).foreground)
    }

    @Test
    fun `every themed shortcut keeps its drawing inside the circle every mask shows`() {
        for (icon: Int in shortcutIcons()) assertMarkInSafeZone(assertNotNull(launcherIcon(icon).monochrome))
    }

    @Test
    fun `every shortcut has the ground of Noche`() {
        for (icon: Int in shortcutIcons()) assertEquals(NOCHE_GROUND, ground(icon))
    }

    @Test
    fun `the labels of a shortcut fit in the launcher`() {
        for (shortcut: LauncherShortcut in installedShortcuts()) {
            assertTrue(shortcut.shortLabel.length <= SHORT_LABEL_LIMIT, shortcut.shortLabel)
            assertTrue(shortcut.longLabel.length <= LONG_LABEL_LIMIT, shortcut.longLabel)
        }
    }

    private fun shortcutIcons(): List<Int> {
        val icons: List<Int> = installedShortcuts().map(LauncherShortcut::icon)
        assertEquals(3, icons.distinct().size)
        return icons
    }

    private fun ground(icon: Int): String = "#%08X".format(assertIs<ColorDrawable>(launcherIcon(icon).background).color)

    private fun assertMarkInSafeZone(layer: Drawable) {
        val centre: Float = LAYER_SIZE / 2f
        val farthest: Float = layer.paintedPixels(LAYER_SIZE, LAYER_SIZE).maxOf { pixel: Point ->
            hypot(pixel.x + 0.5f - centre, pixel.y + 0.5f - centre)
        }

        assertTrue(farthest <= SAFE_ZONE_RADIUS, "the mark reaches $farthest of $SAFE_ZONE_RADIUS")
    }

    private fun launcherIcon(icon: Int): AdaptiveIconDrawable =
        assertIs<AdaptiveIconDrawable>(RuntimeEnvironment.getApplication().getDrawable(icon))

    private companion object {
        const val NOCHE_GROUND: String = "#FF0E0F12"
        const val LAYER_SIZE: Int = 432
        const val SAFE_ZONE_RADIUS: Float = 132f
        const val SHORT_LABEL_LIMIT: Int = 10
        const val LONG_LABEL_LIMIT: Int = 25
    }
}
