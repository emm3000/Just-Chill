package com.emm.justchill.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class EmmColors(
    val bg: Color,
    val surface1: Color,
    val surface2: Color,
    val border: Color,
    val borderFocus: Color,
    val scrim: Color,

    val textPrimary: Color,
    val textSecondary: Color,

    val accent: Color,
    val onAccent: Color,
    val accentInk: Color,
    val accentArea: Color,
    val typedInk: Color,
    val typedGround: Color,
    val typedCurrencyInk: Color,
    val isTypedGroundPainted: Boolean,

    val success: Color,
    val warning: Color,
    val warningGround: Color,
    val danger: Color,
    val dangerGround: Color,

    val red: TagHue,
    val orange: TagHue,
    val yellow: TagHue,
    val green: TagHue,
    val teal: TagHue,
    val blue: TagHue,
    val purple: TagHue,
    val pink: TagHue,
    val brown: TagHue,
    val gray: TagHue,
)

internal val emmLightColors: EmmColors = EmmColors(
    bg = Color(0xFFF3F4EE),
    surface1 = Color(0xFFFFFFFF),
    surface2 = Color(0xFFE4E7DB),
    border = Color(0xFFDADDD0),
    borderFocus = Color(0xFF7C8174),
    scrim = Color(0x8014160F),

    textPrimary = Color(0xFF14160F),
    textSecondary = Color(0xFF55594E),

    accent = Color(0xFFC9F24B),
    onAccent = Color(0xFF14160A),
    accentInk = Color(0xFF14160F),
    accentArea = Color(0xFFC9F24B),
    typedInk = Color(0xFF14160A),
    typedGround = Color(0xFFC9F24B),
    typedCurrencyInk = Color(0xFF14160A),
    isTypedGroundPainted = true,

    success = Color(0xFF0A6647),
    warning = Color(0xFF854800),
    warningGround = Color(0xFFFFE6C2),
    danger = Color(0xFFB3261E),
    dangerGround = Color(0xFFFFDDD8),

    red = TagHue(ground = Color(0xFFFFDAD8), ink = Color(0xFF8C2C30)),
    orange = TagHue(ground = Color(0xFFFFDFC6), ink = Color(0xFF863900)),
    yellow = TagHue(ground = Color(0xFFF7E7BF), ink = Color(0xFF704B00)),
    green = TagHue(ground = Color(0xFFCCF3D8), ink = Color(0xFF006630)),
    teal = TagHue(ground = Color(0xFFC9F1F0), ink = Color(0xFF006364)),
    blue = TagHue(ground = Color(0xFFCFEBFF), ink = Color(0xFF085491)),
    purple = TagHue(ground = Color(0xFFEDE0FF), ink = Color(0xFF5F3D8E)),
    pink = TagHue(ground = Color(0xFFFFDAED), ink = Color(0xFF842D5C)),
    brown = TagHue(ground = Color(0xFFF6E4D6), ink = Color(0xFF6C4A2B)),
    gray = TagHue(ground = Color(0xFFE6E8EB), ink = Color(0xFF4F5359)),
)

internal val emmDarkColors: EmmColors = EmmColors(
    bg = Color(0xFF0E0F12),
    surface1 = Color(0xFF1A1C21),
    surface2 = Color(0xFF2A2D34),
    border = Color(0xFF2A2D34),
    borderFocus = Color(0xFF757A88),
    scrim = Color(0xB8040507),

    textPrimary = Color(0xFFF3F4F6),
    textSecondary = Color(0xFFA2A6B0),

    accent = Color(0xFFC9F24B),
    onAccent = Color(0xFF14160A),
    accentInk = Color(0xFFC9F24B),
    accentArea = Color.Transparent,
    typedInk = Color(0xFFC9F24B),
    typedGround = Color.Transparent,
    typedCurrencyInk = Color(0xFFA2A6B0),
    isTypedGroundPainted = false,

    success = Color(0xFF7BE3BC),
    warning = Color(0xFFFFB454),
    warningGround = Color(0xFF33240F),
    danger = Color(0xFFFF9B8C),
    dangerGround = Color(0xFF3B1B17),

    red = TagHue(ground = Color(0xFF431F1F), ink = Color(0xFFFFA7A4)),
    orange = TagHue(ground = Color(0xFF40230E), ink = Color(0xFFFFB375)),
    yellow = TagHue(ground = Color(0xFF372905), ink = Color(0xFFEEC55E)),
    green = TagHue(ground = Color(0xFF11331F), ink = Color(0xFF7FE4A5)),
    teal = TagHue(ground = Color(0xFF0B3232), ink = Color(0xFF73DFDF)),
    blue = TagHue(ground = Color(0xFF162D43), ink = Color(0xFF8CD0FF)),
    purple = TagHue(ground = Color(0xFF302542), ink = Color(0xFFD8B7FF)),
    pink = TagHue(ground = Color(0xFF3F1F2F), ink = Color(0xFFFFA7D6)),
    brown = TagHue(ground = Color(0xFF35281D), ink = Color(0xFFEAC2A0)),
    gray = TagHue(ground = Color(0xFF2A2B2E), ink = Color(0xFFC7CBD3)),
)

val LocalEmmColors = staticCompositionLocalOf<EmmColors> {
    error("EmmColors not provided. Wrap your composable in EmmTheme.")
}
