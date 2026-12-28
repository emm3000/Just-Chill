package com.emm.justchill.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

@Immutable
data class EmmRadii(
    val rXS: RoundedCornerShape = RoundedCornerShape(4.dp),
    val rS: RoundedCornerShape = RoundedCornerShape(8.dp),
    val rM: RoundedCornerShape = RoundedCornerShape(12.dp),
    val rLTop: RoundedCornerShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    val rTile: RoundedCornerShape = RoundedCornerShape(percent = 32),
    val rBlock: RoundedCornerShape = RoundedCornerShape(24.dp),
    val rFull: RoundedCornerShape = RoundedCornerShape(999.dp),
)

internal val emmRadii: EmmRadii = EmmRadii()

val LocalEmmRadii = staticCompositionLocalOf<EmmRadii> {
    error("EmmRadii not provided. Wrap your composable in EmmTheme.")
}
