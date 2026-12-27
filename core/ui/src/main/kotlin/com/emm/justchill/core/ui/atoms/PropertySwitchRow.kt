package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun <T> PropertySwitchRow(
    icon: ImageVector,
    label: String,
    options: List<SegmentOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    column: Dp = LocalEmmSpacing.current.s4,
) {
    PropertyFrame(
        label = {
            PropertyLabel(
                icon = icon,
                label = label,
                modifier = Modifier.semantics { hideFromAccessibility() },
            )
        },
        value = { Segmented(options = options, selected = selected, onSelect = onSelect, spokenLabel = label) },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = column, vertical = LocalEmmSpacing.current.s1),
    )
}

@PreviewAtom
@Composable
private fun PropertySwitchRowPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            PropertySwitchRow(
                icon = Icons.Outlined.SwapVert,
                label = "Tipo",
                options = listOf(
                    SegmentOption(value = "expense", label = "Gasto"),
                    SegmentOption(value = "income", label = "Ingreso"),
                ),
                selected = "expense",
                onSelect = {},
            )
        }
    }
}
