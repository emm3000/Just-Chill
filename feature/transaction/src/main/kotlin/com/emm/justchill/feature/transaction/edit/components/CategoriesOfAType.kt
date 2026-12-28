package com.emm.justchill.feature.transaction.edit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.capture.components.CategoryChipPress
import com.emm.justchill.feature.transaction.capture.components.CategoryChipRows
import com.emm.justchill.feature.transaction.capture.components.ChipGridFit
import com.emm.justchill.feature.transaction.capture.components.NewCategoryChip
import com.emm.justchill.feature.transaction.capture.components.rememberFitOf
import com.emm.justchill.feature.transaction.edit.EditTransactionPage
import com.emm.justchill.feature.transaction.edit.populatedEditorPage

@Composable
internal fun CategoriesOfAType(
    page: EditTransactionPage.Editing,
    type: TransactionType,
    query: String,
    onPick: (SelectableCategory) -> Unit,
    onAddNew: (NewCategoryRequest) -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val found: List<SelectableCategory> = page.categoriesMatching(query, type)
    val isSearching: Boolean = query.isNotBlank()
    val canCreateHere: Boolean = type == page.type
    val request: NewCategoryRequest = page.newCategoryFor(query)
    val newChip: @Composable (Modifier) -> Unit = { modifier: Modifier ->
        NewCategoryChip(name = request.name, onClick = { onAddNew(request) }, modifier = modifier)
    }
    if (found.isEmpty() && !canCreateHere) return

    SectionTitle(title = type.sectionLabel)
    BoxWithConstraints(modifier = Modifier.padding(horizontal = spacing.s5)) {
        val fitOfAll: ChipGridFit = rememberFitOf(page.categoriesOf(type))

        Column(verticalArrangement = Arrangement.spacedBy(spacing.s2)) {
            CategoryChipRows(
                fit = fitOfAll.copy(categories = found),
                press = CategoryChipPress.Choose(chosen = page.category?.categoryId),
                onPick = onPick,
                lastChip = newChip.takeIf { canCreateHere && !isSearching },
            )
            if (isSearching && canCreateHere) newChip(Modifier.fillMaxWidth())
        }
    }
}

private val TransactionType.sectionLabel: String
    get() = when (this) {
        TransactionType.Spend -> "Gastos"
        TransactionType.Income -> "Ingresos"
    }

@PreviewAtom
@Composable
private fun CategoriesOfATypePreview() {
    EmmTheme {
        Column {
            CategoriesOfAType(
                page = populatedEditorPage(),
                type = TransactionType.Spend,
                query = "",
                onPick = {},
                onAddNew = {},
            )
        }
    }
}
