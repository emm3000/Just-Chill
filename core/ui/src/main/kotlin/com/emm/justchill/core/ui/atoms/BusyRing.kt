package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

private val BusyRingStroke: Dp = 2.dp

@Composable
internal fun BusyRing(ink: Color, modifier: Modifier = Modifier) {
    CircularProgressIndicator(
        color = ink,
        strokeWidth = BusyRingStroke,
        modifier = modifier.clearAndSetSemantics {}.size(LocalEmmSpacing.current.s4),
    )
}
