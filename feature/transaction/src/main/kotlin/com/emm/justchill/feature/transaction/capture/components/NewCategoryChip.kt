package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.ChipTone
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun NewCategoryChip(name: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    EmmChip(
        label = if (name.isEmpty()) "Nueva" else "Crear «$name»",
        onClick = onClick,
        modifier = modifier,
        tone = ChipTone.Outlined,
        spokenLabel = if (name.isEmpty()) "Nueva categoría" else null,
        leading = {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = LocalEmmColors.current.textSecondary,
                modifier = Modifier.size(chipDrawingSize),
            )
        },
    )
}

@PreviewAtom
@Composable
private fun NewCategoryChipPreview() {
    EmmTheme { NewCategoryChip(name = "Mascotas", onClick = {}) }
}
