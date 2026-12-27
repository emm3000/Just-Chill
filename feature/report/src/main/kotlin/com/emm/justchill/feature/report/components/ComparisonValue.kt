package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.atoms.color
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun ComparisonValue(
    text: String,
    description: String,
    directionUp: Boolean?,
    isPositive: Boolean?,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val tone: AmountTone = comparisonTone(isPositive)
    val icon: ImageVector? = comparisonIcon(directionUp)

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.s1),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tone.color(LocalEmmColors.current),
                modifier = Modifier.size(spacing.s4),
            )
        }
        PropertyValue(text = text, tone = tone)
    }
}

internal fun comparisonIcon(directionUp: Boolean?): ImageVector? = when (directionUp) {
    true -> Icons.Outlined.ArrowUpward
    false -> Icons.Outlined.ArrowDownward
    null -> null
}

internal fun comparisonTone(isPositive: Boolean?): AmountTone = when (isPositive) {
    true -> AmountTone.Pos
    false, null -> AmountTone.Neutral
}

@PreviewAtom
@Composable
private fun ComparisonValuePreview() {
    EmmTheme {
        val spacing: EmmSpacing = LocalEmmSpacing.current
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s2),
            modifier = Modifier
                .background(LocalEmmColors.current.bg)
                .padding(spacing.s4),
        ) {
            ComparisonValue(
                text = "S/\u00A0660 · 12%",
                description = "Bajó S/\u00A0660, 12%",
                directionUp = false,
                isPositive = true,
            )
            ComparisonValue(
                text = "S/\u00A00 · 0%",
                description = "Sin cambio, 0%",
                directionUp = null,
                isPositive = null,
            )
        }
    }
}
