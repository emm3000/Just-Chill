package com.emm.justchill.core.preferences

import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.russhwolf.settings.MapSettings
import org.junit.Test
import kotlin.test.assertEquals

class ThemePreferenceTest {

    @Test
    fun `a new install opens dark`() {
        assertEquals(ThemeChoice.Dark, themeIn(MapSettings()))
    }

    @Test
    fun `a phone that already used the app opens dark until it chooses`() {
        assertEquals(ThemeChoice.Dark, themeIn(MapSettings("first_launch_seen" to true)))
    }

    @Test
    fun `each stored name reads as its theme`() {
        val themeByName: Map<String, ThemeChoice> =
            mapOf("dark" to ThemeChoice.Dark, "light" to ThemeChoice.Light, "phone" to ThemeChoice.Phone)

        for ([name: String, theme: ThemeChoice] in themeByName) {
            assertEquals(theme, themeIn(MapSettings("theme" to name)), name)
        }
    }

    @Test
    fun `a name this version does not know opens dark`() {
        assertEquals(ThemeChoice.Dark, themeIn(MapSettings("theme" to "sepia")))
    }

    @Test
    fun `a stored value that is not text opens dark`() {
        assertEquals(ThemeChoice.Dark, themeIn(MapSettings("theme" to 2)))
    }

    @Test
    fun `a choice is told at once to whoever draws with it`() {
        val preference = ThemePreference(MapSettings("theme" to "phone"))

        preference.choose(ThemeChoice.Light)

        assertEquals(ThemeChoice.Light, preference.choice.value)
    }

    @Test
    fun `every choice is still there the next time the app opens`() {
        val settings = MapSettings()

        for (choice: ThemeChoice in ThemeChoice.entries) {
            ThemePreference(settings).choose(choice)

            assertEquals(choice, themeIn(settings))
        }
    }

    private fun themeIn(settings: MapSettings): ThemeChoice = ThemePreference(settings).choice.value
}
