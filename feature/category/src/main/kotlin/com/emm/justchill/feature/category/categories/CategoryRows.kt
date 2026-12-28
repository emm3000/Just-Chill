package com.emm.justchill.feature.category.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QuestionMark
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.ui.atoms.CategoryTile
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun CategoryRow(row: CategoryRowUi, onOpen: () -> Unit) {
    ListRow(
        title = row.name,
        secondLine = row.movementCount,
        end = RowEnd.Chevron,
        lead = { CategoryTile(icon = AppIconCatalog.findById(row.iconId).icon, colorId = row.colorId) },
        action = LabeledAction(label = "Editar", onClick = onOpen),
    )
}

@Composable
internal fun UncategorizedRow(movementCount: String) {
    ListRow(
        title = "Sin categoría",
        secondLine = movementCount,
        end = RowEnd.Bare,
        lead = { CategoryTile(icon = Icons.Rounded.QuestionMark, colorId = null) },
    )
}

@PreviewAtom
@Composable
private fun CategoryRowsPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            CategoryRow(
                row = CategoryRowUi(
                    categoryId = "food",
                    name = "Comida",
                    iconId = "food",
                    colorId = "orange",
                    movementCount = "142 movimientos",
                ),
                onOpen = {},
            )
            UncategorizedRow(movementCount = "2 movimientos")
        }
    }
}
