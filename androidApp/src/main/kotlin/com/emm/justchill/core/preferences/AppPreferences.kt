package com.emm.justchill.core.preferences

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(private val settings: Settings) {

    var firstLaunchSeen: Boolean
        get() = settings.getBoolean(KEY_FIRST_LAUNCH_SEEN, false)
        set(value) {
            settings.putBoolean(KEY_FIRST_LAUNCH_SEEN, value)
            _isFirstLaunchSeen.value = value
        }

    private val _isFirstLaunchSeen: MutableStateFlow<Boolean> = MutableStateFlow(firstLaunchSeen)
    val isFirstLaunchSeen: StateFlow<Boolean> = _isFirstLaunchSeen.asStateFlow()

    private companion object {
        const val KEY_FIRST_LAUNCH_SEEN = "first_launch_seen"
    }
}
