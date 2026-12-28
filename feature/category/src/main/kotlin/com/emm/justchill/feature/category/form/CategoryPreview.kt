package com.emm.justchill.feature.category.form

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun CategoryPreview(form: CategoryFormUi, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val leastHeight: Dp = spacing.s12 + spacing.s2

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = modifier
            .clearAndSetSemantics {}
            .background(color = colors.surface1, shape = RoundedCornerShape(leastHeight / 2))
            .heightIn(min = leastHeight)
            .padding(start = spacing.s5, top = spacing.s2, end = spacing.s6, bottom = spacing.s2),
    ) {
        Icon(
            imageVector = AppIconCatalog.findById(form.iconId).icon,
            contentDescription = null,
            tint = colors.resolvedHue(form.colorId).ink,
            modifier = Modifier.size(spacing.s6),
        )
        Text(
            text = if (form.isNamed) form.name.trim() else "Tu categoría",
            style = LocalEmmType.current.titleM,
            color = if (form.isNamed) colors.textPrimary else colors.textSecondary,
        )
    }
}

@PreviewAtom
@Composable
private fun CategoryPreviewPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            CategoryPreview(
                form = CategoryFormUi(start = CategoryUpdate(name = "Mascotas", icon = "pets", color = "teal")),
            )
        }
    }
}
