package com.emm.justchill.core.preferences

import com.russhwolf.settings.Settings

class AppPreferences(private val settings: Settings) {
    var firstLaunchSeen: Boolean
        get() = settings.getBoolean(KEY_FIRST_LAUNCH_SEEN, false)
        set(value) = settings.putBoolean(KEY_FIRST_LAUNCH_SEEN, value)

    private companion object {
        const val KEY_FIRST_LAUNCH_SEEN = "first_launch_seen"
    }
}
