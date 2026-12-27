package com.emm.justchill.feature.category

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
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
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.core.ui.theme.TagHue

@Composable
internal fun CategoryRow(row: CategoryRowUi, onClick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val icon: ImageVector = remember(row.iconId) { AppIconCatalog.findById(row.iconId).icon }
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isPressed: Boolean by interactionSource.collectIsPressedAsState()
    val ground: Color = if (isPressed) colors.surface1 else Color.Transparent

    CountedCategoryRow(
        name = row.name,
        icon = icon,
        hue = colors.resolvedHue(row.colorId),
        countLabel = row.movementCountLabel,
        modifier = Modifier
            .background(ground)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = "Editar categoría",
                role = Role.Button,
                onClick = onClick,
            ),
    )
}

@Composable
internal fun UncategorizedRow(countLabel: String) {
    CountedCategoryRow(
        name = "Sin categoría",
        icon = Icons.AutoMirrored.Outlined.HelpOutline,
        hue = LocalEmmColors.current.graphite,
        countLabel = countLabel,
        modifier = Modifier.semantics(mergeDescendants = true) {},
    )
}

@Composable
private fun CountedCategoryRow(
    name: String,
    icon: ImageVector,
    hue: TagHue,
    countLabel: String,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.s5, vertical = spacing.s2),
    ) {
        CategoryIconTag(name = name, icon = icon, hue = hue, modifier = Modifier.weight(1f))
        MovementMeta(label = countLabel)
    }
}

@Composable
private fun MovementMeta(label: String) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    Text(
        text = label,
        style = type.labelM,
        color = colors.textTertiary,
    )
}

@PreviewAtom
@Composable
private fun CategoryRowOverflowPreview() {
    EmmTheme {
        CategoryRow(
            row = CategoryRowUi(
                category = Category(
                    CategoryId("1"),
                    "Cuidado personal y salud",
                    "wallet",
                    "green",
                    CategoryType.Spend,
                ),
                movementCount = 999,
            ),
            onClick = {},
        )
    }
}
