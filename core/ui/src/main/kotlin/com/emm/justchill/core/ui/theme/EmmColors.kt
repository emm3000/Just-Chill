package com.emm.justchill.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class EmmColors(
    val bg: Color,
    val surface1: Color,
    val surface2: Color,
    val surface3: Color,
    val border: Color,
    val borderFocus: Color,

    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textDisabled: Color,

    val success: Color,
    val warning: Color,
    val danger: Color,
    val info: Color,

    val accent: Color,

    val slate: TagHue,
    val sage: TagHue,
    val terracotta: TagHue,
    val mauve: TagHue,
    val ochre: TagHue,
    val graphite: TagHue,
)

@Immutable
data class TagHue(val ground: Color, val ink: Color)

internal val emmLightColors: EmmColors = EmmColors(
    bg = Color(0xFFFFFFFF),
    surface1 = Color(0xFFF4F3F1),
    surface2 = Color(0xFFEAE9E6),
    surface3 = Color(0xFFDDDBD7),
    border = Color(0xFFE6E4E0),
    borderFocus = Color(0xFF7A776F),

    textPrimary = Color(0xFF2B2A27),
    textSecondary = Color(0xFF5F5D57),
    textTertiary = Color(0xFF6E6B64),
    textDisabled = Color(0xFFA8A59E),

    success = Color(0xFF2C6B45),
    warning = Color(0xFF86580C),
    danger = Color(0xFFB3382A),
    info = Color(0xFF3D6480),

    accent = Color(0xFFBC4A28),

    slate = TagHue(ground = Color(0xFFD9E4EC), ink = Color(0xFF2A4557)),
    sage = TagHue(ground = Color(0xFFDCE9D8), ink = Color(0xFF2C4A2B)),
    terracotta = TagHue(ground = Color(0xFFF7DCD0), ink = Color(0xFF6B2C17)),
    mauve = TagHue(ground = Color(0xFFEFDDEA), ink = Color(0xFF5B2F50)),
    ochre = TagHue(ground = Color(0xFFF6E6C2), ink = Color(0xFF573D0A)),
    graphite = TagHue(ground = Color(0xFFE6E4E0), ink = Color(0xFF403E39)),
)

internal val emmDarkColors: EmmColors = EmmColors(
    bg = Color(0xFF171614),
    surface1 = Color(0xFF22201E),
    surface2 = Color(0xFF2C2A27),
    surface3 = Color(0xFF383531),
    border = Color(0xFF302E2A),
    borderFocus = Color(0xFF8A857D),

    textPrimary = Color(0xFFECEAE6),
    textSecondary = Color(0xFFB3AFA8),
    textTertiary = Color(0xFF97938B),
    textDisabled = Color(0xFF5F5B55),

    success = Color(0xFF7FBF92),
    warning = Color(0xFFD3A653),
    danger = Color(0xFFE58372),
    info = Color(0xFF8FB1C9),

    accent = Color(0xFFE8805C),

    slate = TagHue(ground = Color(0xFF24333E), ink = Color(0xFFB9D2E2)),
    sage = TagHue(ground = Color(0xFF263526), ink = Color(0xFFBBD8B5)),
    terracotta = TagHue(ground = Color(0xFF472A20), ink = Color(0xFFF3BDA8)),
    mauve = TagHue(ground = Color(0xFF3E2A39), ink = Color(0xFFE3BFD8)),
    ochre = TagHue(ground = Color(0xFF40331A), ink = Color(0xFFEBCD8D)),
    graphite = TagHue(ground = Color(0xFF33312E), ink = Color(0xFFD0CCC4)),
)

val LocalEmmColors = staticCompositionLocalOf<EmmColors> {
    error("EmmColors not provided. Wrap your composable in EmmTheme.")
}
