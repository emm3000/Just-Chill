package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.core.ui.theme.edgeGiveback

@Composable
fun ScreenHeader(
    title: String?,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    titleAction: LabeledAction? = null,
    actionsArtwork: Dp = LocalEmmSpacing.current.s6,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val start: Dp = when {
        onBack != null -> spacing.s5 - spacing.edgeGiveback(spacing.s6)
        titleAction != null -> spacing.s5 - spacing.s2
        else -> spacing.s5
    }
    val end: Dp = if (actions == null) spacing.s5 else spacing.s5 - spacing.edgeGiveback(actionsArtwork)

    Row(modifier = modifier.fillMaxWidth().padding(start = start, top = spacing.s2, end = end)) {
        if (onBack != null) {
            HeaderButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Volver",
                onClick = onBack,
                modifier = Modifier.padding(end = spacing.s1),
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            when {
                title == null -> Unit
                titleAction == null -> HeaderTitle(text = title, modifier = Modifier.semantics { heading() })
                else -> PressableTitle(text = title, action = titleAction)
            }
        }
        if (actions != null) Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
private fun PressableTitle(text: String, action: LabeledAction) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s1),
        modifier = Modifier
            .pillFocusRing(isFocused = isFocused, color = colors.accentInk, corner = spacing.s6)
            .clip(RoundedCornerShape(spacing.s6))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.textPrimary),
                onClickLabel = action.label,
                role = Role.Button,
                onClick = action.onClick,
            )
            .semantics { heading() }
            .padding(horizontal = spacing.s2),
    ) {
        HeaderTitle(text = text, modifier = Modifier.weight(1f, fill = false))
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(spacing.s6),
        )
    }
}

@Composable
private fun HeaderTitle(text: String, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier.heightIn(min = spacing.s12).padding(vertical = spacing.s2),
    ) {
        Text(text = text, style = LocalEmmType.current.titleL, color = LocalEmmColors.current.textPrimary)
    }
}

@PreviewAtom
@Composable
private fun ScreenHeaderPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            ScreenHeader(
                title = "Diciembre",
                titleAction = LabeledAction(label = "Cambiar de mes", onClick = {}),
                actions = {
                    HeaderButton(icon = Icons.Rounded.Search, contentDescription = "Buscar", onClick = {})
                    HeaderButton(icon = Icons.Rounded.Settings, contentDescription = "Ajustes", onClick = {})
                },
            )
            ScreenHeader(
                title = "Categorías",
                onBack = {},
                actionsArtwork = LocalEmmSpacing.current.s12,
                actions = { EmmChip(label = "Nueva", onClick = {}) },
            )
            ScreenHeader(title = "Deudas")
        }
    }
}
