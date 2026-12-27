package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.atoms.Hairline
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun LedgerViewStrip(selected: LedgerView, onSelect: (LedgerView) -> Unit, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier.fillMaxWidth().padding(top = spacing.s2)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.s2),
            modifier = Modifier.padding(horizontal = spacing.s4).selectableGroup(),
        ) {
            LedgerView.entries.forEach { view: LedgerView ->
                LedgerViewTab(view = view, isSelected = view == selected, onClick = { onSelect(view) })
            }
        }
        Hairline(insetStart = spacing.s6, insetEnd = spacing.s6)
    }
}

@Composable
private fun LedgerViewTab(view: LedgerView, isSelected: Boolean, onClick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val ink: Color = if (isSelected) colors.textPrimary else colors.textSecondary
    val underline: Color = if (isSelected) colors.textPrimary else Color.Transparent

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(LocalEmmRadii.current.rS)
            .selectable(
                selected = isSelected,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = spacing.s2)
            .underlined(underline, thickness = spacing.hairline * 2)
            .heightIn(min = spacing.s12),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.s1),
        ) {
            Icon(
                imageVector = view.icon,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(spacing.s4),
            )
            Text(text = view.label, style = LocalEmmType.current.labelL, color = ink, maxLines = 1)
        }
    }
}

private fun Modifier.underlined(color: Color, thickness: Dp): Modifier = drawBehind {
    val height: Float = thickness.toPx()
    drawRect(color = color, topLeft = Offset(0f, size.height - height), size = Size(size.width, height))
}

private val LedgerView.label: String
    get() = when (this) {
        LedgerView.List -> "Lista"
        LedgerView.Categories -> "Categorías"
        LedgerView.Days -> "Días"
    }

private val LedgerView.icon: ImageVector
    get() = when (this) {
        LedgerView.List -> Icons.AutoMirrored.Outlined.Notes
        LedgerView.Categories -> Icons.Outlined.Sell
        LedgerView.Days -> Icons.Outlined.CalendarMonth
    }

@PreviewAtom
@Composable
private fun LedgerViewStripPreview() {
    EmmTheme {
        LedgerViewStrip(
            selected = LedgerView.Categories,
            onSelect = {},
            modifier = Modifier.background(LocalEmmColors.current.bg),
        )
    }
}
