package com.emm.justchill.core.preferences

import android.content.SharedPreferences
import androidx.core.content.edit
import com.emm.justchill.core.phonePreferences
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class AppPreferencesTest {

    @Test
    fun `the key an installed app already holds still reads as opened before`() {
        val installed: SharedPreferences = phonePreferences()
        installed.edit { putBoolean("first_launch_seen", true) }

        assertTrue(AppPreferences(installed).firstLaunchSeen)
    }

    @Test
    fun `an offer of the limit declined stays declined when the app is opened again`() {
        val phone: SharedPreferences = phonePreferences()
        assertFalse(AppPreferences(phone).isLimitOfferDeclined.value)

        AppPreferences(phone).declineLimitOffer()

        assertTrue(AppPreferences(phone).isLimitOfferDeclined.value)
    }
}
