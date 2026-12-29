package com.emm.justchill.feature.home.search.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.atoms.CategoryTile
import com.emm.justchill.core.ui.atoms.EmmSearchField
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.category.resolvedIcon
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.search.SearchCategories
import com.emm.justchill.feature.home.search.SearchIntent
import com.emm.justchill.feature.home.search.SearchIntent.SheetIntent

@Composable
internal fun CategoriesSheet(
    categories: SearchCategories,
    chosenIds: Set<CategoryId>,
    onIntent: (SearchIntent) -> Unit,
) {
    var query: String by rememberSaveable { mutableStateOf("") }

    EmmSheet(onDismissRequest = { onIntent(SheetIntent.CategoriesClosed) }) {
        SheetTitle(text = "Categorías")
        when (categories) {
            SearchCategories.Reading -> LoadingState(modifier = Modifier.weight(1f, fill = false))

            is SearchCategories.Unreadable -> FailedState(
                title = "No pudimos leer tus categorías",
                isRetrying = categories.failure.isRetrying,
                onRetry = { onIntent(SearchIntent.RetryClicked) },
                modifier = Modifier.weight(1f, fill = false),
            )

            is SearchCategories.Read -> CategoryOptions(
                categories = categories,
                query = query,
                onQueryChange = { typed: String -> query = typed },
                chosenIds = chosenIds,
                onToggle = { categoryId: CategoryId -> onIntent(SheetIntent.CategoryToggled(categoryId)) },
            )
        }
        SheetFoot(
            canClear = chosenIds.isNotEmpty(),
            onClear = { onIntent(SheetIntent.CategoriesCleared) },
            onDone = { onIntent(SheetIntent.CategoriesClosed) },
        )
    }
}

@Composable
private fun ColumnScope.CategoryOptions(
    categories: SearchCategories.Read,
    query: String,
    onQueryChange: (String) -> Unit,
    chosenIds: Set<CategoryId>,
    onToggle: (CategoryId) -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val spends: List<SelectableCategory> = categories.matching(CategoryType.Spend, query)
    val incomes: List<SelectableCategory> = categories.matching(CategoryType.Income, query)

    EmmSearchField(
        query = query,
        onQueryChange = onQueryChange,
        hint = "Buscar una categoría",
        modifier = Modifier.padding(horizontal = spacing.s5),
    )
    if (spends.isEmpty() && incomes.isEmpty()) {
        Text(
            text = "Ninguna categoría se llama así.",
            style = LocalEmmType.current.bodyL,
            color = LocalEmmColors.current.textSecondary,
            modifier = Modifier.padding(start = spacing.s5, top = spacing.s5, end = spacing.s5),
        )
    }
    LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
        categorySection(title = "Gastos", options = spends, chosenIds = chosenIds, onToggle = onToggle)
        categorySection(title = "Ingresos", options = incomes, chosenIds = chosenIds, onToggle = onToggle)
    }
}

private fun LazyListScope.categorySection(
    title: String,
    options: List<SelectableCategory>,
    chosenIds: Set<CategoryId>,
    onToggle: (CategoryId) -> Unit,
) {
    if (options.isEmpty()) return

    item(key = title, contentType = "section") { SectionTitle(title = title) }
    items(
        items = options,
        key = { category: SelectableCategory -> category.categoryId.value },
        contentType = { "category" },
    ) { category: SelectableCategory ->
        ListRow(
            title = category.name,
            end = RowEnd.Check(isSelected = category.categoryId in chosenIds, canChooseSeveral = true),
            lead = { CategoryTile(icon = category.resolvedIcon, colorId = category.colorId) },
            action = LabeledAction(
                label = if (category.categoryId in chosenIds) "Quitar" else "Elegir",
                onClick = { onToggle(category.categoryId) },
            ),
        )
    }
}
