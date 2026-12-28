package com.emm.justchill.feature.profile.replace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.Block
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun LeftAloneBlock(text: LeftAloneText, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Block(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.s3)) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(spacing.s6),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = text.title, style = LocalEmmType.current.titleM, color = colors.textPrimary)
                Text(text = text.detail, style = LocalEmmType.current.bodyL, color = colors.textSecondary)
            }
        }
    }
}
