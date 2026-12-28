package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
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
fun PageOpening(
    hasCover: Boolean,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
    iconHue: TagHue? = null,
    column: Dp = LocalEmmSpacing.current.s4,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val tileModifier: Modifier = Modifier.padding(start = column, bottom = spacing.s1)

    when {
        hasCover && icon != null -> Box(modifier = modifier, contentAlignment = Alignment.BottomStart) {
            val tileOverlap: Dp = spacing.s12 / 2
            PageCover(modifier = Modifier.padding(bottom = tileOverlap + spacing.s1))
            PageTile(icon = icon, hue = iconHue, modifier = tileModifier)
        }

        hasCover -> PageCover(modifier = modifier)

        icon != null -> PageTile(icon = icon, hue = iconHue, modifier = modifier.then(tileModifier))
    }
}

@Composable
private fun PageTile(icon: ImageVector, hue: TagHue?, modifier: Modifier = Modifier) {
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
private fun PageOpeningPreview() {
    EmmTheme {
        PageOpening(hasCover = true, icon = Icons.Outlined.CalendarMonth)
    }
}
