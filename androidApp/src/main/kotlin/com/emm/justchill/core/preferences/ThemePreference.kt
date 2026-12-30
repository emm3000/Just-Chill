package com.emm.justchill.core.preferences

import android.content.SharedPreferences
import androidx.core.content.edit
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.feature.profile.ThemeSetting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val KEY_THEME: String = "theme"

class ThemePreference(private val preferences: SharedPreferences) : ThemeSetting {

    private val chosen: MutableStateFlow<ThemeChoice> = MutableStateFlow(preferences.storedTheme() ?: ThemeChoice.Dark)

    override val choice: StateFlow<ThemeChoice> = chosen.asStateFlow()

    override fun choose(choice: ThemeChoice) {
        preferences.edit { putString(KEY_THEME, choice.storedName) }
        chosen.value = choice
    }
}

private val ThemeChoice.storedName: String
    get() = when (this) {
        ThemeChoice.Dark -> "dark"
        ThemeChoice.Light -> "light"
        ThemeChoice.Phone -> "phone"
    }

private fun SharedPreferences.storedTheme(): ThemeChoice? {
    val name: String? = textOrNull(KEY_THEME)
    return ThemeChoice.entries.find { choice: ThemeChoice -> choice.storedName == name }
}

private fun SharedPreferences.textOrNull(key: String): String? = try {
    getString(key, null)
} catch (_: ClassCastException) {
    null
}
