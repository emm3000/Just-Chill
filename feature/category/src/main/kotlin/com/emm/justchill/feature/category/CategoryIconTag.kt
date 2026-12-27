package com.emm.justchill.feature.category

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.ui.atoms.CategoryTag
import com.emm.justchill.core.ui.atoms.IconTile
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.TagHue

@Composable
internal fun CategoryIconTag(name: String, icon: ImageVector, hue: TagHue, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s3),
        modifier = modifier,
    ) {
        IconTile(icon = icon)
        CategoryTag(name = name, hue = hue)
    }
}

@PreviewAtom
@Composable
private fun CategoryIconTagPreview() {
    EmmTheme {
        val colors: EmmColors = LocalEmmColors.current
        val spacing: EmmSpacing = LocalEmmSpacing.current
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s3),
            modifier = Modifier
                .background(colors.bg)
                .padding(spacing.s4),
        ) {
            CategoryIconTag(
                name = "Sin categoría",
                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                hue = colors.graphite,
            )
            CategoryIconTag(
                name = "Cuidado personal, salud y seguros de la familia",
                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                hue = colors.sage,
            )
        }
    }
}
