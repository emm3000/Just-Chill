package com.emm.justchill.core.preferences

import android.content.SharedPreferences
import androidx.core.content.edit
import com.emm.justchill.core.phonePreferences
import com.emm.justchill.core.presentation.theme.ThemeChoice
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class ThemePreferenceTest {

    private val phone: SharedPreferences = phonePreferences()

    @Test
    fun `a new install opens dark`() {
        assertEquals(ThemeChoice.Dark, themeWhenOpened())
    }

    @Test
    fun `a phone that already used the app opens dark until it chooses`() {
        phone.edit { putBoolean("first_launch_seen", true) }

        assertEquals(ThemeChoice.Dark, themeWhenOpened())
    }

    @Test
    fun `each stored name reads as its theme`() {
        val themeByName: Map<String, ThemeChoice> =
            mapOf("dark" to ThemeChoice.Dark, "light" to ThemeChoice.Light, "phone" to ThemeChoice.Phone)

        for ([name: String, theme: ThemeChoice] in themeByName) {
            phone.edit { putString("theme", name) }

            assertEquals(theme, themeWhenOpened(), name)
        }
    }

    @Test
    fun `a name this version does not know opens dark`() {
        phone.edit { putString("theme", "sepia") }

        assertEquals(ThemeChoice.Dark, themeWhenOpened())
    }

    @Test
    fun `a stored value that is not text opens dark`() {
        phone.edit { putInt("theme", 2) }

        assertEquals(ThemeChoice.Dark, themeWhenOpened())
    }

    @Test
    fun `a choice is told at once to whoever draws with it`() {
        phone.edit { putString("theme", "phone") }
        val preference = ThemePreference(phone)

        preference.choose(ThemeChoice.Light)

        assertEquals(ThemeChoice.Light, preference.choice.value)
    }

    @Test
    fun `every choice is still there the next time the app opens`() {
        for (choice: ThemeChoice in ThemeChoice.entries) {
            ThemePreference(phone).choose(choice)

            assertEquals(choice, themeWhenOpened())
        }
    }

    private fun themeWhenOpened(): ThemeChoice = ThemePreference(phone).choice.value
}
