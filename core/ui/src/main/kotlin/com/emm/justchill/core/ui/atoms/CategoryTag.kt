package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.core.ui.theme.TagHue

private val TagVerticalInset: Dp = 2.dp

@Composable
fun CategoryTag(name: String, hue: TagHue, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Text(
        text = name,
        style = LocalEmmType.current.labelL,
        color = hue.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .background(hue.ground, LocalEmmRadii.current.rXS)
            .padding(horizontal = spacing.s2, vertical = TagVerticalInset),
    )
}

@PreviewAtom
@Composable
private fun CategoryTagPreview() {
    EmmTheme {
        val colors: EmmColors = LocalEmmColors.current
        val spacing: EmmSpacing = LocalEmmSpacing.current
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.s2),
            verticalArrangement = Arrangement.spacedBy(spacing.s2),
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.bg)
                .padding(spacing.s4),
        ) {
            CategoryTag(name = "Casa", hue = colors.slate)
            CategoryTag(name = "Freelance", hue = colors.sage)
            CategoryTag(name = "Comida", hue = colors.terracotta)
            CategoryTag(name = "Regalos", hue = colors.mauve)
            CategoryTag(name = "Transporte", hue = colors.ochre)
            CategoryTag(name = "Sin categoría", hue = colors.graphite)
            CategoryTag(name = "Cuidado personal, salud y seguros de la familia", hue = colors.slate)
        }
    }
}
