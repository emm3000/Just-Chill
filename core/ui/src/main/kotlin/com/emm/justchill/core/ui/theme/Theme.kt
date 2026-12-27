package com.emm.justchill.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val materialLightScheme: ColorScheme = lightColorScheme().paintedWith(emmLightColors)

private val materialDarkScheme: ColorScheme = darkColorScheme().paintedWith(emmDarkColors)

private fun ColorScheme.paintedWith(colors: EmmColors): ColorScheme = copy(
    background = colors.bg,
    onBackground = colors.textPrimary,
    surface = colors.surface1,
    onSurface = colors.textPrimary,
    surfaceVariant = colors.surface2,
    onSurfaceVariant = colors.textSecondary,
    surfaceContainer = colors.surface1,
    surfaceContainerLow = colors.surface1,
    surfaceContainerHigh = colors.surface2,
    surfaceContainerHighest = colors.surface3,
    primary = colors.textPrimary,
    onPrimary = colors.bg,
    primaryContainer = colors.surface2,
    onPrimaryContainer = colors.textPrimary,
    secondary = colors.surface2,
    onSecondary = colors.textPrimary,
    error = colors.danger,
    onError = colors.bg,
    outline = colors.border,
    outlineVariant = colors.border,
)

@Composable
fun EmmTheme(content: @Composable () -> Unit) {
    val isDark: Boolean = isSystemInDarkTheme()

    CompositionLocalProvider(
        LocalEmmColors provides if (isDark) emmDarkColors else emmLightColors,
        LocalEmmType provides emmType,
        LocalEmmSpacing provides emmSpacing,
        LocalEmmRadii provides emmRadii,
    ) {
        MaterialTheme(
            colorScheme = if (isDark) materialDarkScheme else materialLightScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
