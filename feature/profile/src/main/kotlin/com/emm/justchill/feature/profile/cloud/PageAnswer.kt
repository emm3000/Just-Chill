package com.emm.justchill.feature.profile.cloud

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun PageAnswer(icon: ImageVector, tint: Color, title: String, detail: String, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier.padding(horizontal = spacing.s5)) {
        IconPlate(icon = icon, tint = tint, size = spacing.s16)
        Text(
            text = title,
            style = LocalEmmType.current.headlineL.copy(lineBreak = LineBreak.Heading),
            color = colors.textPrimary,
            modifier = Modifier.padding(top = spacing.s4).semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
        )
        Text(
            text = detail,
            style = LocalEmmType.current.bodyL,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = spacing.s2).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
