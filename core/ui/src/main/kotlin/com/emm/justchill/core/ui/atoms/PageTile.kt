package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.TagHue

private val PageGlyphSize: Dp = 28.dp

@Composable
internal fun PageTile(icon: ImageVector, hue: TagHue?, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val shape: Shape = LocalEmmRadii.current.rM
    val ground: Color = hue?.ground ?: colors.bg
    val edge: Color = hue?.ground ?: colors.border

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(spacing.s12)
            .background(ground, shape)
            .border(spacing.hairline, edge, shape),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = hue?.ink ?: colors.accentInk,
            modifier = Modifier.size(PageGlyphSize),
        )
    }
}

@PreviewAtom
@Composable
private fun PageTilePreview() {
    EmmTheme {
        PageTile(icon = Icons.Outlined.CalendarMonth, hue = null)
    }
}
