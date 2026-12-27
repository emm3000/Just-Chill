package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

@Composable
internal fun isKeyboardOpen(): Boolean {
    val density: Density = LocalDensity.current
    val imeInsets: WindowInsets = WindowInsets.ime
    val isOpen: Boolean by remember(density, imeInsets) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    return isOpen
}
