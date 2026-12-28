package com.emm.justchill.feature.profile

import com.emm.justchill.core.presentation.theme.ThemeChoice
import kotlinx.coroutines.flow.StateFlow

interface ThemeSetting {

    val choice: StateFlow<ThemeChoice>

    fun choose(choice: ThemeChoice)
}
