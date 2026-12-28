package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.emm.justchill.core.ui.theme.EmmTheme

internal const val SMALL_PHONE: String = "w360dp-h640dp-xxhdpi"
internal const val LARGE_FONT_SCALE: Float = 1.3f

@Composable
internal fun WithFontScale(fontScale: Float, isDark: Boolean = true, content: @Composable () -> Unit) {
    val density: Density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
        EmmTheme(isDark = isDark, content = content)
    }
}
