package com.emm.justchill.core.preferences

import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.feature.profile.ThemeSetting
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val KEY_THEME: String = "theme"

class ThemePreference(private val settings: Settings) : ThemeSetting {

    private val chosen: MutableStateFlow<ThemeChoice> = MutableStateFlow(settings.storedTheme() ?: ThemeChoice.Dark)

    override val choice: StateFlow<ThemeChoice> = chosen.asStateFlow()

    override fun choose(choice: ThemeChoice) {
        settings.putString(KEY_THEME, choice.storedName)
        chosen.value = choice
    }
}

private val ThemeChoice.storedName: String
    get() = when (this) {
        ThemeChoice.Dark -> "dark"
        ThemeChoice.Light -> "light"
        ThemeChoice.Phone -> "phone"
    }

private fun Settings.storedTheme(): ThemeChoice? {
    val name: String? = textOrNull(KEY_THEME)
    return ThemeChoice.entries.find { choice: ThemeChoice -> choice.storedName == name }
}

private fun Settings.textOrNull(key: String): String? = try {
    getStringOrNull(key)
} catch (_: ClassCastException) {
    null
}
