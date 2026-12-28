package com.emm.justchill

import android.app.Activity
import android.os.Build
import androidx.annotation.StyleRes
import androidx.core.view.WindowCompat
import com.emm.justchill.core.presentation.theme.ThemeChoice

@StyleRes
internal fun windowTheme(isDark: Boolean): Int = if (isDark) R.style.Theme_JustChill else R.style.Theme_JustChill_Light

internal fun Activity.paintWindow(isDark: Boolean) {
    setTheme(windowTheme(isDark))
    window.setBackgroundDrawableResource(
        if (isDark) R.color.window_background else R.color.window_background_light,
    )
    WindowCompat.getInsetsController(window, window.decorView).apply {
        isAppearanceLightStatusBars = !isDark
        isAppearanceLightNavigationBars = !isDark
    }
}

internal fun Activity.showNextSplashIn(choice: ThemeChoice) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) splashScreen.setSplashScreenTheme(splashTheme(choice))
}

@StyleRes
private fun splashTheme(choice: ThemeChoice): Int = when (choice) {
    ThemeChoice.Dark -> R.style.Theme_JustChill
    ThemeChoice.Light -> R.style.Theme_JustChill_Light
    ThemeChoice.Phone -> R.style.Theme_JustChill_Phone
}
