package com.emm.justchill.feature.profile

import com.emm.justchill.core.presentation.theme.ThemeChoice
import kotlinx.coroutines.flow.MutableStateFlow

internal class HeldTheme(initial: ThemeChoice = ThemeChoice.Dark) : ThemeSetting {

    override val choice: MutableStateFlow<ThemeChoice> = MutableStateFlow(initial)

    override fun choose(choice: ThemeChoice) {
        this.choice.value = choice
    }
}
