package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun IconPlate(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = LocalEmmColors.current.textPrimary,
    size: Dp = TileSize,
) {
    Tile(
        ground = LocalEmmColors.current.surface1,
        shape = LocalEmmRadii.current.rTile,
        size = size,
        modifier = modifier,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(LocalEmmSpacing.current.s6 * (size / TileSize)),
        )
    }
}

@PreviewAtom
@Composable
private fun IconPlatePreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            IconPlate(icon = Icons.Rounded.Speed)
            IconPlate(icon = Icons.Rounded.Speed, size = LocalEmmSpacing.current.s16)
        }
    }
}
