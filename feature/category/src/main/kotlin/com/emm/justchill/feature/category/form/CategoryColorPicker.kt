package com.emm.justchill.feature.category.form

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.presentation.category.colorLabel
import com.emm.justchill.core.presentation.category.selectableColorIds
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

private const val COLORS_PER_LINE: Int = 5

@Composable
internal fun CategoryColorPicker(form: CategoryFormUi, onChange: (CategoryFormChange) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column {
        SectionTitle(title = "Color")
        Column(modifier = Modifier.padding(horizontal = spacing.s5).selectableGroup()) {
            selectableColorIds.chunked(COLORS_PER_LINE).forEach { line: List<String> ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    line.forEach { colorId: String ->
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
                            ColorOption(
                                colorId = colorId,
                                isSelected = colorId == form.colorId,
                                onClick = { onChange(CategoryFormChange.ColorPicked(colorId)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorOption(colorId: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val shape: Shape = LocalEmmRadii.current.rFull
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()
    val ring: Color = colors.pickedRing(isSelected = isSelected, isFocused = isFocused)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(spacing.s12 + spacing.s2)
            .clip(shape)
            .border(width = spacing.hairline * 2, color = ring, shape = shape)
            .selectable(
                selected = isSelected,
                interactionSource = interactionSource,
                indication = ripple(color = colors.textPrimary),
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { contentDescription = colorLabel(colorId) },
    ) {
        Box(
            modifier = Modifier
                .size(spacing.s10 + spacing.s1)
                .background(color = colors.resolvedHue(colorId).ink, shape = shape),
        )
    }
}

@PreviewAtom
@Composable
private fun CategoryColorPickerPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            CategoryColorPicker(
                form = CategoryFormUi(start = CategoryUpdate(name = "Mascotas", icon = "pets", color = "teal")),
                onChange = {},
            )
        }
    }
}
