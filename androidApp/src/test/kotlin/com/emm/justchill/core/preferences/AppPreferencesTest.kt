package com.emm.justchill.core.preferences

import com.russhwolf.settings.MapSettings
import org.junit.Test
import kotlin.test.assertTrue

class AppPreferencesTest {

    @Test
    fun `the key an installed app already holds still reads as opened before`() {
        val installed = MapSettings("first_launch_seen" to true)

        assertTrue(AppPreferences(installed).firstLaunchSeen)
    }
}
