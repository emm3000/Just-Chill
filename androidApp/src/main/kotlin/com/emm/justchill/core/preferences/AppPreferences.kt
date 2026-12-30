package com.emm.justchill.core.preferences

import android.content.SharedPreferences
import androidx.core.content.edit
import com.emm.justchill.feature.home.LimitOffer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(private val preferences: SharedPreferences) : LimitOffer {

    var firstLaunchSeen: Boolean
        get() = preferences.getBoolean(KEY_FIRST_LAUNCH_SEEN, false)
        set(value) {
            preferences.edit { putBoolean(KEY_FIRST_LAUNCH_SEEN, value) }
            _isFirstLaunchSeen.value = value
        }

    private val _isFirstLaunchSeen: MutableStateFlow<Boolean> = MutableStateFlow(firstLaunchSeen)
    val isFirstLaunchSeen: StateFlow<Boolean> = _isFirstLaunchSeen.asStateFlow()

    private val _isLimitOfferDeclined: MutableStateFlow<Boolean> =
        MutableStateFlow(preferences.getBoolean(KEY_LIMIT_OFFER_DECLINED, false))
    override val isLimitOfferDeclined: StateFlow<Boolean> = _isLimitOfferDeclined.asStateFlow()

    override fun declineLimitOffer() {
        preferences.edit { putBoolean(KEY_LIMIT_OFFER_DECLINED, true) }
        _isLimitOfferDeclined.value = true
    }

    private companion object {
        const val KEY_FIRST_LAUNCH_SEEN = "first_launch_seen"
        const val KEY_LIMIT_OFFER_DECLINED = "limit_offer_declined"
    }
}
