package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Suppress("LongParameterList")
@Composable
fun PropertyRow(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    action: LabeledAction? = null,
    enabled: Boolean = true,
    column: Dp = LocalEmmSpacing.current.s4,
    value: @Composable () -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val target: Modifier = if (action != null) {
        Modifier
            .pressableRow(onClickLabel = action.label, enabled = enabled, onClick = action.onClick)
            .heightIn(min = spacing.s12)
    } else {
        Modifier
            .semantics(mergeDescendants = true) {}
            .heightIn(min = spacing.s8)
    }

    PropertyFrame(
        label = { PropertyLabel(icon = icon, label = label, enabled = enabled) },
        modifier = modifier
            .fillMaxWidth()
            .then(target)
            .padding(horizontal = column, vertical = spacing.s1),
        value = value,
    )
}

@PreviewAtom
@Composable
private fun PropertyRowPreview() {
    EmmTheme {
        val colors: EmmColors = LocalEmmColors.current
        Column(modifier = Modifier.background(colors.bg)) {
            PropertyRow(icon = Icons.Outlined.DragHandle, label = "Neto") {
                PropertyValue(text = "+S/\u00A01,234,567.00", tone = AmountTone.Pos)
            }
            PropertyRow(
                icon = Icons.Outlined.Sell,
                label = "Categoría",
                action = LabeledAction(label = "Cambiar categoría", onClick = {}),
            ) {
                CategoryTag(name = "Comida", hue = colors.terracotta)
            }
            PropertyRow(
                icon = Icons.Outlined.CalendarToday,
                label = "Fecha",
                action = LabeledAction(label = "Cambiar fecha", onClick = {}),
            ) {
                PropertyValue(text = "Hoy, 25 de diciembre")
            }
            PropertyRow(
                icon = Icons.Outlined.CalendarToday,
                label = "Fecha",
                action = LabeledAction(label = "Cambiar fecha", onClick = {}),
                enabled = false,
            ) {
                PropertyValue(text = "Guarda primero", tone = AmountTone.Mute)
            }
        }
    }
}
