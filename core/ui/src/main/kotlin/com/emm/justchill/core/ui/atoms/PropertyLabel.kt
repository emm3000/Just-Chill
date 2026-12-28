package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun PropertyLabel(icon: ImageVector, label: String, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors: EmmColors = LocalEmmColors.current
    val color: Color = if (enabled) colors.textSecondary else colors.textTertiary
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s2),
        modifier = modifier,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(spacing.s5),
        )
        Text(text = label, style = LocalEmmType.current.bodyM, color = color)
    }
}

@PreviewAtom
@Composable
private fun PropertyLabelPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            PropertyLabel(icon = Icons.Outlined.CalendarToday, label = "Fecha")
        }
    }
}
