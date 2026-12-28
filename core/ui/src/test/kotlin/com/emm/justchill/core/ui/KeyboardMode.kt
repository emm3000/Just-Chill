package com.emm.justchill.core.ui

import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager

internal object KeyboardMode : InputModeManager {

    override val inputMode: InputMode = InputMode.Keyboard

    override fun requestInputMode(inputMode: InputMode): Boolean = inputMode == InputMode.Keyboard
}
