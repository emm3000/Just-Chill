package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.presentation.category.CategoryIcon
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.TagHue

@Composable
fun CategoryTile(icon: ImageVector, colorId: String?, modifier: Modifier = Modifier) {
    val hue: TagHue = LocalEmmColors.current.resolvedHue(colorId)

    Tile(ground = hue.ground, shape = LocalEmmRadii.current.rTile, modifier = modifier) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = hue.ink,
            modifier = Modifier.size(LocalEmmSpacing.current.s6),
        )
    }
}

@PreviewAtom
@Composable
private fun CategoryTilePreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            CategoryTile(icon = CategoryIcon.Food.icon, colorId = "orange")
            CategoryTile(icon = CategoryIcon.Car.icon, colorId = "blue")
            CategoryTile(icon = CategoryIcon.Wallet.icon, colorId = null)
        }
    }
}
