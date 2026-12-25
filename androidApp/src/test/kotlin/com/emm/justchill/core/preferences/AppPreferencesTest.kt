package com.emm.justchill.core.preferences

import com.russhwolf.settings.MapSettings
import org.junit.Test
import kotlin.test.assertTrue

class AppPreferencesTest {

    @Test
    fun `an install that already passed the manifesto still reads as having seen it`() {
        val installed = MapSettings("first_launch_seen" to true)

        assertTrue(AppPreferences(installed).firstLaunchSeen)
    }
}
