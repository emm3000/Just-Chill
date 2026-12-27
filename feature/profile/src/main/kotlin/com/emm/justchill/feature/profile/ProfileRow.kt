package com.emm.justchill.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.emm.justchill.core.ui.atoms.ChevronTrailing
import com.emm.justchill.core.ui.atoms.Hairline
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun ProfileRow(
    icon: ImageVector,
    label: String,
    onClick: (() -> Unit)?,
    meta: String = "",
    isNavigable: Boolean = false,
    enabled: Boolean = true,
    busy: Boolean = false,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val active: Boolean = enabled || busy
    val target: Modifier = if (onClick != null) {
        pressableRow(onClick = onClick, enabled = enabled)
    } else {
        Modifier.semantics(mergeDescendants = true) {}
    }

    Hairline(insetStart = spacing.s4, insetEnd = spacing.s4)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(target)
            .heightIn(min = spacing.s12)
            .padding(horizontal = spacing.s4, vertical = spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s3),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) colors.textSecondary else colors.textTertiary,
            modifier = Modifier.size(spacing.s5),
        )
        RowText(label = label, meta = meta, active = active, modifier = Modifier.weight(1f))
        if (isNavigable) ChevronTrailing()
    }
}

@Composable
private fun RowText(label: String, meta: String, active: Boolean, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current

    Column(modifier = modifier) {
        Text(
            text = label,
            style = type.bodyL.copy(fontWeight = FontWeight.W500),
            color = if (active) colors.textPrimary else colors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (meta.isNotEmpty()) {
            Text(
                text = meta,
                style = type.bodyM,
                color = if (active) colors.textSecondary else colors.textDisabled,
            )
        }
    }
}

@Composable
private fun pressableRow(onClick: () -> Unit, enabled: Boolean): Modifier {
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isPressed: Boolean by interactionSource.collectIsPressedAsState()
    val ground: Color = if (isPressed) LocalEmmColors.current.surface1 else Color.Transparent
    return Modifier
        .background(ground)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
}
