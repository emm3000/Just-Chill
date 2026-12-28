package com.emm.justchill.core.ui.theme

import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

private const val MIDDLE_LUMINANCE: Float = 0.5f

@Composable
internal fun DialogWindowTheme() {
    val colors: EmmColors = LocalEmmColors.current
    val view: View = LocalView.current
    val window: Window = (view.parent as? DialogWindowProvider)?.window ?: return
    val isGroundLight: Boolean = colors.bg.luminance() > MIDDLE_LUMINANCE

    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = isGroundLight
            isAppearanceLightNavigationBars = isGroundLight
        }
        window.setDimAmount(colors.scrim.alpha)
    }
}
